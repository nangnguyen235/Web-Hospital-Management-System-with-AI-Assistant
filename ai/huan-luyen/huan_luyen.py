#!/usr/bin/env python3
"""Huấn luyện trợ lý TheHos (agent gọi công cụ, BR-23): QLoRA → gộp → chấm → GGUF Q4_K_M → thehos-mo-hinh.zip.

Notebook Kaggle (`thehos_chatbot_kaggle.ipynb`) gọi từng bước bằng MỘT TIẾN TRÌNH PYTHON MỚI, nên:
  - luôn import đúng thư viện vừa cài, không trộn với bản Kaggle cài sẵn đã nạp trong kernel
    (lỗi "cannot import name 'slice_logits_to_keep'", ImportError ở get_peft_model — gặp 2026-11-19);
  - bước xong là GPU được trả hết, bước sau không bị tràn VRAM vì bước trước;
  - file trung gian nằm ở thư mục tạm (`tam`), tab Output của Kaggle chỉ còn đúng thehos-mo-hinh.zip.

Các bước — chạy lại an toàn, bước đã xong thì bỏ qua (xóa thư mục kết quả của bước đó để làm lại):
  train      QLoRA 4-bit (nf4, tính FP16 — T4 không có bf16) → tam/lora/, tam/ket-qua-train.json
  gop-cham   gộp LoRA (FP32 trên CPU) → FP16 → chấm bộ giữ riêng → tam/gop/, tam/ban-giao/
  gguf       llama.cpp: chuyển GGUF + lượng tử hóa (lỗi thì q8_0) → tam/ban-giao/*.gguf
  dong-goi   GGUF + thong-tin.json + kết quả chấm → <dau_ra>/thehos-mo-hinh.zip, rồi dọn tam/
  tat-ca     chạy lần lượt 4 bước trên, mỗi bước một tiến trình

Dùng:  python huan_luyen.py <bước> <cau-hinh.json>
cau-hinh.json chỉ cần các khóa muốn đổi so với MAC_DINH; bắt buộc có "du_lieu", "tam", "dau_ra".
Script này đi kèm dataset (sinh_du_lieu.py chép vào dau-ra/kaggle/) cùng danh_gia.py, cong-cu.json, loc-dau-ra.json,
yeu-cau-kaggle.txt. Mẫu train là hội thoại nhiều lượt có gọi công cụ, render bằng chat template của Qwen kèm `tools`
= cong-cu.json — đúng như ai-model render lúc chạy (ai/dich-vu/mo_hinh.py).
"""
from __future__ import annotations

import os

# Phải đặt TRƯỚC khi import torch/transformers (bước nào cũng là tiến trình mới nên luôn kịp).
os.environ["CUDA_VISIBLE_DEVICES"] = os.environ.get("THEHOS_GPU", "0")   # 1,5B: một T4 là đủ; 2 GPU → DataParallel lỗi
os.environ.setdefault("PYTORCH_CUDA_ALLOC_CONF", "expandable_segments:True")   # bớt phân mảnh VRAM
os.environ["USE_TF"] = "0"                      # Kaggle cài sẵn TF + Keras 3: transformers 4.x thấy TF là import Trainer lỗi
os.environ["TOKENIZERS_PARALLELISM"] = "false"
os.environ["HF_HUB_DISABLE_PROGRESS_BARS"] = "1"   # thanh tiến độ in hàng nghìn dòng qua ống dẫn — tự in tiến độ thay
os.environ.setdefault("TRANSFORMERS_VERBOSITY", "warning")

import json
import random
import shutil
import subprocess
import sys
import time
import zipfile
from datetime import datetime, timezone
from pathlib import Path

PHIEN_BAN_SCRIPT = "2026-11-20"   # notebook so chuỗi này để báo "dataset cũ" — đổi script thì tăng ngày

MAC_DINH = {
    "mo_hinh_goc": "Qwen/Qwen2.5-1.5B-Instruct",   # Apache-2.0
    "ten": "thehos-agent",       # → thehos-agent-q4_k_m.gguf (= HIS_AI_TEP_MO_HINH mặc định)
    "thu_nhanh": False,          # chạy thử trên CPU: 2 bước train, 6 câu đánh giá, không đòi GPU
    "batch": 1,                  # batch 2 tràn VRAM T4 (13,7/14,6 GiB, 2026-11-19)
    "tich_luy": 16,              # batch hiệu dụng = batch × tich_luy = 16
    "so_epoch": 2,               # ~2.900 mẫu dài ~1.500 token (có 6 công cụ) — 2 epoch khoảng 2–3 giờ trên T4
    "toc_do_hoc": 2e-4,
    "do_dai_toi_da": 2048,       # token — đo 2026-11-20: dài nhất 1.733, trung bình 1.346 (prompt có 6 công cụ)
    "qlora": True,               # 4-bit nf4 (bitsandbytes) — đủ VRAM T4 cho câu dài; False = LoRA trên bản FP32
    "lora_r": 16,
    "lora_alpha": 32,
    "lora_dropout": 0.05,
    "luong_tu": "Q4_K_M",        # ~1 GB, chạy ~1,2 GB RAM trong ai-model (EC2 t3.medium 4 GiB)
    "llama_cpp_tag": "b12059",   # llama.cpp 2026-11-02 — chỉ dùng script chuyển GGUF + llama-quantize
    "lo_cham": 8,                # số câu sinh cùng lúc khi chấm (prompt dài hơn bản cũ)
}
LORA_MODULES = ["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"]
TEN_ZIP = "thehos-mo-hinh.zip"


# ---------------------------------------------------------------- tiện ích chung

def doc_cau_hinh(duong_dan: str) -> dict:
    ch = {**MAC_DINH, **json.loads(Path(duong_dan).read_text(encoding="utf-8"))}
    for k in ("du_lieu", "tam", "dau_ra"):
        if not ch.get(k):
            raise SystemExit(f"cau-hinh.json thiếu khóa '{k}'")
    if ch["thu_nhanh"]:
        ch["tich_luy"] = min(ch["tich_luy"], 2)
    return ch


def doc_jsonl(p: Path) -> list[dict]:
    with open(p, encoding="utf-8") as f:
        return [json.loads(d) for d in f if d.strip()]


def ghi_json(p: Path, du_lieu: dict) -> None:
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(du_lieu, ensure_ascii=False, indent=2), encoding="utf-8")


def chay(lenh: list, cwd=None) -> None:
    """Chạy lệnh con, in log ngay (stdout + stderr gộp), lỗi thì dừng kèm mã lỗi."""
    print("$", " ".join(map(str, lenh)), flush=True)
    p = subprocess.Popen([str(x) for x in lenh], cwd=cwd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                         text=True, encoding="utf-8", errors="replace", env={**os.environ, "PYTHONIOENCODING": "utf-8"})
    for dong in p.stdout:
        print(dong, end="", flush=True)
    if p.wait() != 0:
        raise RuntimeError(f"Lệnh lỗi (mã {p.returncode}): {' '.join(map(str, lenh[:3]))}")


def thu_vien() -> dict:
    import torch, transformers, peft, accelerate
    kq = {"torch": torch.__version__, "transformers": transformers.__version__, "peft": peft.__version__,
          "accelerate": accelerate.__version__}
    try:
        import bitsandbytes
        kq["bitsandbytes"] = bitsandbytes.__version__
    except ImportError:
        pass
    return kq


def doc_cong_cu(ch: dict) -> list[dict]:
    """Định nghĩa 6 công cụ — cùng file với backend (tro-ly-ai/cong-cu.json), sinh_du_lieu.py chép vào dataset."""
    return json.loads((Path(ch["du_lieu"]) / "cong-cu.json").read_text(encoding="utf-8"))


def nap_danh_gia(ch: dict):
    sys.dont_write_bytecode = True   # dataset chỉ đọc; không để __pycache__ lọt vào đâu cả
    sys.path.insert(0, str(Path(ch["du_lieu"])))
    import danh_gia
    return danh_gia


# ---------------------------------------------------------------- bước 1: train

def ma_hoa(tok, messages: list[dict], tools: list[dict]) -> dict:
    """Học MỌI lượt của trợ lý (lời gọi công cụ lẫn câu trả lời); system, user, kết quả công cụ bị che nhãn -100.

    Lượt i của trợ lý = render(messages[:i+1]) trừ render(messages[:i], add_generation_prompt) — đúng phần mô hình tự
    sinh lúc chạy thật (ai-model render cùng template, cùng tools).
    """
    def render(ds, them_dau=False):
        return tok.apply_chat_template(ds, tools=tools, tokenize=False, add_generation_prompt=them_dau)

    du = render(messages)
    hoc: list[tuple[int, int]] = []
    for i, m in enumerate(messages):
        if m["role"] != "assistant":
            continue
        dau, sau = render(messages[:i], True), render(messages[:i + 1])
        assert sau.startswith(dau) and du.startswith(sau), "Template chat không nối tiếp — không che nhãn được"
        hoc.append((len(dau), len(sau)))
    assert hoc, "Mẫu không có lượt nào của trợ lý"
    ids, nhan, vt = [], [], 0
    for a, b in hoc:   # token hóa từng đoạn: đoạn học bắt đầu đúng ở token mô hình sinh ra lúc chạy thật
        doan = tok(du[vt:a], add_special_tokens=False)["input_ids"]
        ids += doan
        nhan += [-100] * len(doan)
        doan = tok(du[a:b], add_special_tokens=False)["input_ids"]
        ids += doan
        nhan += doan
        vt = b
    return {"input_ids": ids, "labels": nhan}


def buoc_train(ch: dict) -> None:
    tam = Path(ch["tam"])
    lora, kq_file, ckpt = tam / "lora", tam / "ket-qua-train.json", tam / "checkpoint"
    if (lora / "adapter_config.json").exists() and kq_file.exists():
        print(f"Đã train xong trước đó ({lora}) — bỏ qua. Muốn train lại: xóa {lora} và {kq_file}.")
        return

    import torch
    from peft import LoraConfig, get_peft_model
    from transformers import (AutoModelForCausalLM, AutoTokenizer, Trainer, TrainerCallback, TrainingArguments,
                              set_seed)

    set_seed(42)
    gpu = torch.cuda.is_available()
    if gpu:
        print("GPU:", torch.cuda.get_device_name(0), "| compute capability", torch.cuda.get_device_capability(0))
    elif not ch["thu_nhanh"]:
        raise SystemExit("Không thấy GPU: Settings → Accelerator → GPU T4 x2, rồi chạy lại từ ô 1.")
    print("Thư viện:", thu_vien(), flush=True)

    tok = AutoTokenizer.from_pretrained(ch["mo_hinh_goc"])
    if tok.pad_token_id is None:
        tok.pad_token = tok.eos_token
    tools = doc_cong_cu(ch)
    tat_ca = [ma_hoa(tok, m["messages"], tools) for m in doc_jsonl(Path(ch["du_lieu"]) / "train.jsonl")]
    dai = [len(x["input_ids"]) for x in tat_ca]
    ds = [x for x in tat_ca if len(x["input_ids"]) <= ch["do_dai_toi_da"]]
    print(f"{len(ds)} mẫu | dài nhất {max(dai)} token | trung bình {sum(dai) / len(dai):.0f} | "
          f"bỏ {len(tat_ca) - len(ds)} mẫu dài hơn {ch['do_dai_toi_da']}")
    random.Random(42).shuffle(ds)
    so_val = max(20, len(ds) // 20)
    ds_val, ds_train = ds[:so_val], ds[so_val:]

    # kiểm bằng mắt: PHẦN ĐƯỢC HỌC chỉ gồm các lượt của trợ lý (<tool_call>… và câu trả lời) + <|im_end|>
    x = max(ds_train[:50], key=lambda m: sum(n != -100 for n in m["labels"]))
    print("----- MẪU ĐẦU VÀO -----\n" + tok.decode(x["input_ids"]))
    print("----- PHẦN ĐƯỢC HỌC -----\n" + tok.decode([t for t, n in zip(x["input_ids"], x["labels"]) if n != -100]))
    print("-----------------------", flush=True)

    print(f"Nạp mô hình gốc {ch['mo_hinh_goc']} (lần đầu tải ~3 GB)…", flush=True)
    if ch["qlora"] and gpu:
        # QLoRA: trọng số gốc 4-bit nf4, tính FP16 (T4 không có bf16); adapter LoRA FP32 → train FP16 AMP ổn định
        from peft import prepare_model_for_kbit_training
        from transformers import BitsAndBytesConfig
        bnb = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_quant_type="nf4", bnb_4bit_use_double_quant=True,
                                 bnb_4bit_compute_dtype=torch.float16)
        model = AutoModelForCausalLM.from_pretrained(ch["mo_hinh_goc"], quantization_config=bnb, dtype=torch.float16,
                                                     device_map={"": 0})
        model = prepare_model_for_kbit_training(model, use_gradient_checkpointing=True,
                                                gradient_checkpointing_kwargs={"use_reentrant": False})
    else:
        # Ghi rõ FP32: config Qwen khai bf16 mà T4 không có bf16 → nạp FP32, train FP16 AMP
        # (nạp FP16 → "Attempting to unscale FP16 gradients"). Chạy thử trên CPU cũng đi nhánh này.
        model = AutoModelForCausalLM.from_pretrained(ch["mo_hinh_goc"], dtype=torch.float32)
        model.gradient_checkpointing_enable(gradient_checkpointing_kwargs={"use_reentrant": False})
        model.enable_input_require_grads()
    model.config.use_cache = False
    model = get_peft_model(model, LoraConfig(r=ch["lora_r"], lora_alpha=ch["lora_alpha"],
                                             lora_dropout=ch["lora_dropout"], task_type="CAUSAL_LM",
                                             target_modules=LORA_MODULES))
    model.print_trainable_parameters()

    pad = tok.pad_token_id

    def gop_lo(lo):
        d = max(len(x["input_ids"]) for x in lo)
        return {
            "input_ids": torch.tensor([x["input_ids"] + [pad] * (d - len(x["input_ids"])) for x in lo]),
            "labels": torch.tensor([x["labels"] + [-100] * (d - len(x["labels"])) for x in lo]),
            "attention_mask": torch.tensor([[1] * len(x["input_ids"]) + [0] * (d - len(x["input_ids"])) for x in lo]),
        }

    class TienDo(TrainerCallback):
        """In một dòng mỗi lần log: bước, loss, thời gian còn lại (thay thanh tiến độ tqdm)."""

        def on_train_begin(self, args, state, control, **kw):
            self.t0, self.buoc0 = time.time(), state.global_step
            print(f"Bắt đầu train: {state.max_steps} bước "
                  f"(batch {ch['batch']} × tích lũy {ch['tich_luy']}, {ch['so_epoch']} epoch)", flush=True)

        def on_log(self, args, state, control, logs=None, **kw):
            if not logs:
                return
            da = time.time() - self.t0
            xong = max(state.global_step - self.buoc0, 1)
            con = da / xong * (state.max_steps - state.global_step)
            so = " | ".join(f"{k} {v:.4g}" for k, v in logs.items()
                            if k in ("loss", "eval_loss", "learning_rate", "epoch") and isinstance(v, (int, float)))
            print(f"bước {state.global_step}/{state.max_steps} | {so} | đã chạy {da / 60:.0f} phút, "
                  f"còn khoảng {con / 60:.0f} phút", flush=True)

    args = TrainingArguments(
        output_dir=str(ckpt), num_train_epochs=ch["so_epoch"], max_steps=2 if ch["thu_nhanh"] else -1,
        per_device_train_batch_size=ch["batch"], per_device_eval_batch_size=ch["batch"],
        gradient_accumulation_steps=ch["tich_luy"], learning_rate=ch["toc_do_hoc"], lr_scheduler_type="cosine",
        warmup_steps=10, logging_steps=10, eval_strategy="steps", eval_steps=50, save_strategy="steps",
        save_steps=50, save_total_limit=2, fp16=gpu, report_to="none", remove_unused_columns=False, seed=42,
        dataloader_num_workers=0, disable_tqdm=True,
    )
    trainer = Trainer(model=model, args=args, train_dataset=ds_train, eval_dataset=ds_val, data_collator=gop_lo,
                      callbacks=[TienDo()])
    try:   # bỏ bộ in dict thô mặc định khi tắt tqdm — TienDo in gọn hơn
        from transformers.trainer_callback import PrinterCallback
        trainer.remove_callback(PrinterCallback)
    except ImportError:
        pass

    co_ckpt = any(ckpt.glob("checkpoint-*"))
    if co_ckpt:
        print("Thấy checkpoint của lần chạy trước trong phiên này → chạy tiếp từ đó.")
    try:
        kq = trainer.train(resume_from_checkpoint=True if co_ckpt else None)
        loss_val = None if ch["thu_nhanh"] else trainer.evaluate()["eval_loss"]
    except torch.cuda.OutOfMemoryError:
        raise SystemExit("HẾT VRAM khi train. Ô 1: thêm SUA = {\"do_dai_toi_da\": 1024} rồi chạy lại từ ô 1 "
                         "(mỗi bước là tiến trình mới nên không cần Restart).")

    trainer.save_model(str(lora))
    tok.save_pretrained(str(lora))
    ghi_json(kq_file, {
        "train_loss": kq.training_loss, "val_loss": loss_val, "fp16": gpu, "qlora": bool(ch["qlora"] and gpu),
        "gpu": torch.cuda.get_device_name(0) if gpu else None, "thu_vien": thu_vien(),
        "du_lieu": {"train": len(ds_train), "val": len(ds_val), "bo_qua_dai": len(tat_ca) - len(ds)},
    })
    print("train loss", round(kq.training_loss, 4), "| val loss", loss_val, "| đã lưu LoRA vào", lora)


# ---------------------------------------------------------------- bước 2: gộp + chấm

def buoc_gop_cham(ch: dict) -> None:
    tam = Path(ch["tam"])
    lora, gop, bg, kq_file = tam / "lora", tam / "gop", tam / "ban-giao", tam / "ket-qua-danh-gia.json"
    if kq_file.exists() and (gop / "config.json").exists():
        print(f"Đã gộp và chấm trước đó — bỏ qua. Muốn làm lại: xóa {gop} và {kq_file}.")
        return
    if not (lora / "adapter_config.json").exists():
        raise SystemExit("Chưa có LoRA — chạy bước train (ô 3) trước.")

    import torch
    from peft import PeftModel
    from transformers import AutoModelForCausalLM, AutoTokenizer

    danh_gia = nap_danh_gia(ch)
    tools = doc_cong_cu(ch)
    tok = AutoTokenizer.from_pretrained(str(lora))
    if not (gop / "config.json").exists():
        # Adapter train trên bản 4-bit vẫn gộp vào bản gốc FP32 (cách làm chuẩn của QLoRA); bộ chấm đo lại sau khi gộp
        print("Gộp LoRA vào mô hình gốc (FP32 trên CPU) rồi lưu FP16…", flush=True)
        goc = AutoModelForCausalLM.from_pretrained(ch["mo_hinh_goc"], dtype=torch.float32)
        m = PeftModel.from_pretrained(goc, str(lora)).merge_and_unload()
        m.config.use_cache = True
        m.to(torch.float16).save_pretrained(str(gop))
        tok.save_pretrained(str(gop))
        del m, goc
        print("Bản gộp:", sorted(p.name for p in gop.iterdir()), flush=True)

    gpu = torch.cuda.is_available()
    m = AutoModelForCausalLM.from_pretrained(str(gop), dtype=torch.float16 if gpu else torch.float32)
    m = m.to("cuda" if gpu else "cpu").eval()
    tok.padding_side = "left"
    ds_dg = doc_jsonl(Path(ch["du_lieu"]) / "danh-gia.jsonl")
    if ch["thu_nhanh"]:
        ds_dg = ds_dg[:6]
    ket_qua, lo_n = [], ch["lo_cham"]
    for i in range(0, len(ds_dg), lo_n):
        lo = ds_dg[i:i + lo_n]
        prompt = [tok.apply_chat_template(x["messages"], tools=tools, tokenize=False, add_generation_prompt=True)
                  for x in lo]
        enc = tok(prompt, return_tensors="pt", padding=True, add_special_tokens=False).to(m.device)
        with torch.no_grad():
            ra = m.generate(**enc, max_new_tokens=256, do_sample=False, repetition_penalty=1.1,
                            pad_token_id=tok.pad_token_id)
        for x, o in zip(lo, ra):
            # <tool_call> không phải token đặc biệt → vẫn còn trong chuỗi để chấm việc chọn công cụ
            tl = tok.decode(o[enc["input_ids"].shape[1]:], skip_special_tokens=True).strip()
            ket_qua.append({"mau": x, "tra_loi": tl, "diem": danh_gia.cham_diem(x, tl)})
        print(f"chấm {len(ket_qua)}/{len(ds_dg)}", flush=True)

    ty_le, dat = danh_gia.tong_hop(ket_qua)
    bg.mkdir(parents=True, exist_ok=True)
    (bg / "danh-gia-kaggle.md").write_text(
        danh_gia.bao_cao_markdown(ket_qua, f"Đánh giá {ch['ten']} trên Kaggle (FP16, trước lượng tử hóa)"),
        encoding="utf-8")
    with open(bg / "tra-loi-kaggle.jsonl", "w", encoding="utf-8") as f:   # đủ mọi câu → chấm lại khi đổi bộ chấm
        for k in ket_qua:
            f.write(json.dumps({"loai": k["mau"]["loai"], "cau_hoi": danh_gia.cau_hoi(k["mau"]),
                                "tra_loi": k["tra_loi"], "diem": k["diem"]}, ensure_ascii=False) + "\n")
    ghi_json(kq_file, {"danh_gia": ty_le, "dat": dat, "so_cau": len(ds_dg)})

    for k, v in ty_le.items():
        print(f"  {k:16s} {v:6.1%}")
    print("ĐẠT" if dat else "CHƯA ĐẠT — xem danh-gia-kaggle.md trong thehos-mo-hinh.zip; vẫn tiếp tục tạo GGUF")
    for k in ket_qua[:5]:
        print("\n>>", danh_gia.cau_hoi(k["mau"]), "\n<<", k["tra_loi"])


# ---------------------------------------------------------------- bước 3: GGUF

def buoc_gguf(ch: dict) -> None:
    tam = Path(ch["tam"])
    gop, bg, llama = tam / "gop", tam / "ban-giao", tam / "llama.cpp"
    co = sorted(bg.glob("*.gguf")) if bg.exists() else []
    if co:
        print(f"Đã có {co[0].name} — bỏ qua. Muốn làm lại: xóa {co[0]}.")
        return
    if not (gop / "config.json").exists():
        raise SystemExit("Chưa có bản gộp — chạy bước gộp + chấm (ô 4) trước.")
    if not shutil.which("git"):
        raise SystemExit("Máy không có git — không tải được llama.cpp.")

    # KHÔNG cài requirements của llama.cpp: file đó ghim torch bản CPU, sẽ phá môi trường GPU.
    # transformers đã cài đúng bản llama.cpp b12059 ghim (4.57.6) → script chuyển GGUF chạy trên bản nó được kiểm.
    if not (llama / "convert_hf_to_gguf.py").exists():
        shutil.rmtree(llama, ignore_errors=True)   # clone dở lần trước
        chay(["git", "-c", "core.longpaths=true", "clone", "--depth", "1", "--branch", ch["llama_cpp_tag"],
              "https://github.com/ggml-org/llama.cpp", llama])
    f16 = tam / f"{ch['ten']}-f16.gguf"
    chuyen = [sys.executable, llama / "convert_hf_to_gguf.py", gop, "--outfile"]
    if not f16.exists():
        chay(chuyen + [f16, "--outtype", "f16"])

    bg.mkdir(parents=True, exist_ok=True)
    gguf = bg / f"{ch['ten']}-{ch['luong_tu'].lower()}.gguf"
    try:
        build = llama / "build"
        chay(["cmake", "-S", llama, "-B", build, "-DCMAKE_BUILD_TYPE=Release", "-DGGML_CUDA=OFF", "-DLLAMA_CURL=OFF",
              "-DLLAMA_BUILD_TESTS=OFF", "-DLLAMA_BUILD_EXAMPLES=OFF", "-DLLAMA_BUILD_SERVER=OFF"])
        chay(["cmake", "--build", build, "--config", "Release", "--target", "llama-quantize",
              "-j", str(os.cpu_count() or 4)])
        qbin = next(p for p in build.rglob("*") if p.is_file() and p.name in ("llama-quantize", "llama-quantize.exe"))
        chay([qbin, f16, gguf, ch["luong_tu"]])
    except (RuntimeError, OSError, StopIteration) as e:
        print("Không lượng tử hóa được bằng llama-quantize:", e, "→ lùi sang q8_0 (lớn hơn ~60 %, vẫn chạy được)")
        gguf.unlink(missing_ok=True)
        gguf = bg / f"{ch['ten']}-q8_0.gguf"
        chay(chuyen + [gguf, "--outtype", "q8_0"])
    f16.unlink(missing_ok=True)
    print(gguf.name, f"{gguf.stat().st_size / 1e6:.0f} MB")


# ---------------------------------------------------------------- bước 4: đóng gói

def buoc_dong_goi(ch: dict) -> None:
    tam, dau_ra = Path(ch["tam"]), Path(ch["dau_ra"])
    bg = tam / "ban-giao"
    goi = dau_ra / TEN_ZIP
    gguf = sorted(bg.glob("*.gguf")) if bg.exists() else []
    if not gguf:
        if goi.exists():
            print(f"Đã đóng gói trước đó: {goi} — tải file này ở tab Output.")
            return
        raise SystemExit("Chưa có file .gguf — chạy bước GGUF (ô 5) trước.")
    gguf = gguf[0]
    kq_train = json.loads((tam / "ket-qua-train.json").read_text(encoding="utf-8"))
    kq_dg = json.loads((tam / "ket-qua-danh-gia.json").read_text(encoding="utf-8"))

    ghi_json(bg / "thong-tin.json", {
        "thoi_gian": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "mo_hinh_goc": ch["mo_hinh_goc"], "file": gguf.name, "luong_tu": gguf.stem.rsplit("-", 1)[-1],
        "thu_vien": {**kq_train["thu_vien"], "llama_cpp": ch["llama_cpp_tag"], "script": PHIEN_BAN_SCRIPT},
        "gpu": kq_train["gpu"],
        "tham_so": {"epoch": ch["so_epoch"], "lr": ch["toc_do_hoc"], "batch": ch["batch"] * ch["tich_luy"],
                    "lora_r": ch["lora_r"], "lora_alpha": ch["lora_alpha"], "do_dai_toi_da": ch["do_dai_toi_da"],
                    "fp16": kq_train["fp16"], "qlora": kq_train.get("qlora", False)},
        "du_lieu": {**kq_train["du_lieu"], "danh_gia": kq_dg["so_cau"]},
        "ket_qua": {"train_loss": kq_train["train_loss"], "val_loss": kq_train["val_loss"],
                    "danh_gia": kq_dg["danh_gia"], "dat": kq_dg["dat"]},
    })

    # Đúng các file thư mục mo-hinh/ cần, nằm ở GỐC zip → giải nén thẳng vào mo-hinh/ (scripts/nap-mo-hinh.sh --zip)
    can = [gguf.name, "thong-tin.json", "danh-gia-kaggle.md", "tra-loi-kaggle.jsonl"]
    dau_ra.mkdir(parents=True, exist_ok=True)
    tam_zip = goi.with_suffix(".zip.dang-ghi")
    with zipfile.ZipFile(tam_zip, "w") as z:
        for ten in can:   # .gguf đã lượng tử hóa, nén thêm không nhỏ đi → lưu nguyên cho nhanh
            z.write(bg / ten, ten, compress_type=zipfile.ZIP_STORED if ten.endswith(".gguf") else zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(tam_zip) as z:
        assert z.testzip() is None, "File zip hỏng — chạy lại ô này"
        co = {i.filename: i.file_size for i in z.infolist()}
    assert sorted(co) == sorted(can), co
    if not ch["thu_nhanh"] and co[gguf.name] < 500e6:
        raise SystemExit(f"{gguf.name} chỉ {co[gguf.name] / 1e6:.0f} MB — không phải mô hình 1,5B (~1 GB), xem log ô 5")
    tam_zip.replace(goi)

    # Dọn: LoRA, bản gộp, checkpoint, llama.cpp (có file .gguf từ vựng mẫu dễ tải nhầm) — dự án không dùng
    shutil.rmtree(tam, ignore_errors=True)
    con_lai = sorted(p.name for p in dau_ra.iterdir() if p != goi and not p.name.startswith("."))
    if con_lai:
        print("CẢNH BÁO: Output còn", con_lai, f"— CHỈ tải {goi.name}")
    print(f"\nXONG. Tải {goi.name} ({goi.stat().st_size / 1e6:.0f} MB) ở tab Output. Bên trong:")
    for ten, kt in co.items():
        print(f"  {ten:32s} {kt / 1e6:8.1f} MB")
    print("Kết quả chấm:", "ĐẠT" if kq_dg["dat"] else "CHƯA ĐẠT", kq_dg["danh_gia"])


# ---------------------------------------------------------------- điểm vào

BUOC = {"train": buoc_train, "gop-cham": buoc_gop_cham, "gguf": buoc_gguf, "dong-goi": buoc_dong_goi}


def main() -> None:
    if len(sys.argv) != 3 or sys.argv[1] not in (*BUOC, "tat-ca"):
        raise SystemExit(f"Dùng: python {Path(__file__).name} <{'|'.join(BUOC)}|tat-ca> <cau-hinh.json>")
    buoc, duong_dan = sys.argv[1], sys.argv[2]
    if buoc == "tat-ca":
        for b in BUOC:
            chay([sys.executable, "-u", __file__, b, duong_dan])
        return
    ch = doc_cau_hinh(duong_dan)
    Path(ch["tam"]).mkdir(parents=True, exist_ok=True)
    t0 = time.time()
    print(f"== Bước {buoc} | script {PHIEN_BAN_SCRIPT} | {'CHẠY THỬ NHANH' if ch['thu_nhanh'] else 'chạy thật'}",
          flush=True)
    BUOC[buoc](ch)
    print(f"== Xong bước {buoc} sau {(time.time() - t0) / 60:.1f} phút", flush=True)


if __name__ == "__main__":
    main()
