"""Đối chiếu loss và gradient trên Qwen2 nhỏ khởi tạo ngẫu nhiên, không tải trọng số."""
import sys
import tempfile
from functools import partial
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "huan-luyen"))
from huan_luyen import gop_lo, loss_tro_ly

import torch
from peft import LoraConfig, get_peft_model
from transformers import Qwen2Config, Qwen2ForCausalLM, Trainer, TrainingArguments

torch.set_num_threads(1)
torch.manual_seed(42)
config = Qwen2Config(vocab_size=64, hidden_size=32, intermediate_size=64, num_hidden_layers=1,
                     num_attention_heads=4, num_key_value_heads=2, use_cache=False)
model = get_peft_model(Qwen2ForCausalLM(config), LoraConfig(task_type="CAUSAL_LM", r=4, target_modules=["q_proj"]))
model.gradient_checkpointing_enable(gradient_checkpointing_kwargs={"use_reentrant": False})
rows = [
    dict(input_ids=[1, 2, 3, 4, 5, 6, 7], labels=[-100, -100, 3, 4, -100, -100, 7]),
    dict(input_ids=[1, 2, 3, 5, 6], labels=[-100, -100, -100, 5, 6]),
]
batch = gop_lo(rows, 0)
full = torch.tensor([rows[0]["labels"], rows[1]["labels"] + [-100, -100]])
ref = model(input_ids=batch["input_ids"], attention_mask=batch["attention_mask"], labels=full).loss
ref.backward()
grads = [p.grad.clone() for p in model.parameters() if p.requires_grad]
model.zero_grad()
labels = batch.pop("labels")
loss = loss_tro_ly(model(**batch), labels)
loss.backward()
torch.testing.assert_close(loss, ref)
for old, new in zip(grads, (p.grad for p in model.parameters() if p.requires_grad), strict=True):
    torch.testing.assert_close(new, old)
print("Loss và gradient khớp", loss.item())
model.zero_grad()
with tempfile.TemporaryDirectory() as tmp:
    args = TrainingArguments(output_dir=tmp, use_cpu=True, report_to="none", num_train_epochs=1,
                             per_device_train_batch_size=2, gradient_accumulation_steps=2,
                             group_by_length=True, eval_strategy="epoch", save_strategy="no",
                             remove_unused_columns=False, prediction_loss_only=True, disable_tqdm=True)
    trainer = Trainer(model=model, args=args, train_dataset=rows * 2, eval_dataset=rows,
                      data_collator=partial(gop_lo, pad=0), compute_loss_func=loss_tro_ly)
    result = trainer.train()
    torch.testing.assert_close(result.training_loss, ref.item())
    assert any("eval_loss" in x for x in trainer.state.log_history)
