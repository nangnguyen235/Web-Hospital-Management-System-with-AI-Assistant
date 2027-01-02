"""Chạy trong Kaggle sau khi gắn dữ liệu TheHos và ViMedical."""
import hashlib
import json
import random
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

import bo_sung as bs
import du_lieu_ngoai as ngoai
import sinh_du_lieu as s


def key(q):
    return " ".join(re.findall(r"\w+", bs.khong_dau(q)))


def questions(row):
    return [m["content"] for m in row["messages"] if m["role"] == "user"]


def digest(x):
    return hashlib.sha256(x.encode()).hexdigest()[:20]


def nhom(q):
    # Đổi ngày, khoa hay cách viết không biến câu cùng khuôn thành test độc lập.
    t = key(q)
    for k in sorted(s.TEN_KHOA, key=len, reverse=True):
        t = re.sub(r"\b"+key(k)+r"\b", "KHOA", t)
    t = re.sub(r"\b(?:hom nay|ngay mai|ngay kia|tuan nay|tuan sau|mai|sang|chieu|\d+)\b", "TG", t)
    return digest(re.sub(r"(TG\s*)+", "TG ", t).strip())


def gan(row, src, group=None):
    q = questions(row)[0]
    return dict(row, nguon=src, nhom=group or nhom(q))


def chia(rows, seed=42):
    groups = defaultdict(list)
    for x in rows:
        groups[x["nhom"]].append(x)
    keys = sorted(groups)
    random.Random(seed).shuffle(keys)
    train, val = [], []
    target = round(len(rows)*.1)
    for k in keys:
        (val if len(val)+len(groups[k]) <= target else train).extend(groups[k])
    return train, val


def verify(parts):
    seen = set()
    for rows in parts:
        if not rows:
            raise ValueError("Tập trống")
        keys = {k for x in rows for k in [x["nhom"], *(digest(key(q)) for q in questions(x))]}
        if seen & keys:
            raise ValueError("Trùng nhóm hoặc câu hỏi giữa các tập")
        seen |= keys
    s.kiem_tra([(x["loai"], x["messages"]) for x in parts[0]+parts[1]], parts[2])


def gop_nhom(rows):
    """Liên kết cả các lượt hỏi tiếp dùng chung câu chữ, không dựa vào ID khoa."""
    parent = {}

    def find(k):
        parent.setdefault(k,k)
        while parent[k] != k:
            parent[k] = parent[parent[k]]
            k = parent[k]
        return k

    for x in rows:
        for q in questions(x):
            parent[find(digest(key(q)))] = find(x["nhom"])
    for x in rows:
        x["nhom"] = find(x["nhom"])


def tao(cau_hf, csv_path):
    groups, stats, raw = ngoai.gan_nhan(cau_hf,s.TEN_KHOA,s.kb.KHOA_MAC_DINH)
    old = s.hoi_quy_ngoai(groups)
    test = [gan(x,"hoi_quy") for x in s.sinh_danh_gia(random.Random(4242),old)]
    if len(test) != 246:
        raise ValueError("Khác bộ hồi quy 246 mẫu, kiểm tra phiên bản dữ liệu nguồn")
    r = random.Random(42)
    # Trộn theo loại để giới hạn không bỏ hết nhóm cuối.
    new = list(bs.thu_moi())
    for k in s.TEN_KHOA:
        c = s.Canh(r)
        new.append(s._dg("hoi_tiep",c.he_thong()+[s.nguoi("Tôi dự định qua khoa "+k),
            s.tro_ly("Bạn định khám hôm nào?"),s.nguoi("Cho xin các suất trống bên ấy vào buổi sáng")],
            {"cong_cu":"tim_lich_kham","tham_so":{"khoa_id":c.id_khoa[k],"buoi":"SANG"}}))
    r.shuffle(new)
    test += [gan(x,"moi") for x in new[:254]]
    reserved = {key(q) for x in test for q in questions(x)}
    blocked = {x["nhom"] for x in test}
    counts = Counter()
    out = []
    seen = set()
    skipped = Counter()

    def add(sample, src, group=None):
        if not sample:
            return False
        loai, msgs = sample
        # Không dùng lời chào chung làm khóa cho nhiều ý định khác nhau.
        if msgs[2]["content"] == "Xin chào" and len(msgs)>4 and msgs[4]["role"]=="user":
            msgs = msgs[:2]+msgs[4:]
        x = gan({"loai":loai,"messages":msgs},src,group)
        qs = tuple(map(key,questions(x)))
        if x["nhom"] in blocked or reserved.intersection(qs):
            skipped["trung_test"] += 1
            return False
        if qs in seen:
            skipped["trung_cau"] += 1
            return False
        seen.add(qs)
        out.append(x)
        counts[src] += 1
        return True

    # Các mẫu gốc và các kịch bản nhiều lượt mới.
    for pair in s.sinh_train(r):
        add(pair,"thehos")
    for k in s.kb.KHOA:
        for q in k["train"]:
            for mau in bs.TIEP:
                add(s.mau_hoi_tiep(r,q,mau),"thehos")
    for f in s.kb.FAQ:
        d = s.doan_gan_nhat(f["tai_lieu"])
        for q in f["hoi"]:
            for a in ["Mình dùng điện thoại, ", "Nhờ giải thích giúp, ", "Mới dùng TheHos, "]:
                add(s.mau_tra_cuu(r,a+q,d,r.choice(f["tra_loi"]),"huong_dan"),"thehos",nhom(q))
    for sample in bs.nghiep_vu(r):
        if counts["thehos"] >= 3600:
            break
        add(sample,"thehos")

    for pair,base in bs.mo_rong(r):
        if counts["thehos"] >= 3600:
            break
        add(pair,"thehos",nhom(base) if base else None)

    def outside(q,typ,src,group=None):
        if any(x in q.lower() for x in ["[đã ẩn]", "địa chỉ", "facebook", "zalo", "http", "số nhà", "@"]):
            skipped["can_ra_soat"] += 1
            return False
        if typ == "cap_cuu":
            pair = s.mau_khong_cong_cu(r,q,r.choice(s.kb.TRA_LOI_CAP_CUU),typ)
        elif typ == "thuoc":
            pair = s.mau_thuoc(r,q)
        else:
            pair = s.mau_trieu_chung(r,q)
        return add(pair,src,group)

    # Lấy luân phiên để các khoa nhỏ cũng được chọn.
    pools = [list(qs) for qs in groups.values()]
    for pool in pools:
        r.shuffle(pool)
    while any(pools) and counts["huggingface"] < 1400:
        for pool in pools:
            if pool and counts["huggingface"] < 1400:
                q = pool.pop()
                outside(q,ngoai.phan_loai(q,s.TEN_KHOA,s.kb.KHOA_MAC_DINH)[0],"huggingface")

    by_disease = Counter()
    # Khoá gần trùng trên mô tả gốc, trước khi thay câu kết.
    fingerprints = defaultdict(list)
    endings = ["Tôi nên đăng ký khám ở khoa nào?", "Nhờ hướng dẫn đi khám.", "Nên khám đâu ạ?",
               "Có thể gợi ý chuyên khoa không?", "Tôi cần gặp bác sĩ khoa nào?", ""]
    for disease,q in ngoai.doc_vimedical(csv_path):
        if counts["kaggle"] >= 1000:
            break
        if by_disease[disease]>=3 or len(q)<25 or "thể đang bị bệnh gì" in q.lower():
            continue
        words = set(key(q).split())
        if any(len(words & w) >= .83*len(words | w) for w in fingerprints[disease]):
            skipped["gan_trung_kaggle"] += 1
            continue
        label = ngoai.phan_loai(q,s.TEN_KHOA,s.kb.KHOA_MAC_DINH)
        if label and outside((q+". "+r.choice(endings)).strip(),label[0],"kaggle",digest(disease)):
            fingerprints[disease].append(words)
            by_disease[disease]+=1

    gop_nhom(out)
    train,val = chia(out)
    r.shuffle(train)
    verify([train,val,test])
    print(counts, len(train),len(val),len(test),skipped)
    return {"train":train,"validation":val,"test":test},dict(bo_qua=skipped,loc_huggingface=stats,
            so_cau_goc_hf=raw,so_nhom_kaggle=len(by_disease),trung_nhom=0)


def chuan_bi(csv_path, hf_path, ra):
    def save(name,data):
        (ra/name).write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding="utf8")

    parts,quality = tao(ngoai.doc_huggingface(hf_path),csv_path)
    ra.mkdir(parents=True,exist_ok=True)
    stats = {}
    for name,rows in parts.items():
        with (ra/(name+".jsonl")).open("w",encoding="utf8",newline="\n") as f:
            for x in rows:
                print(json.dumps(x,ensure_ascii=False),file=f)
        stats[name] = dict(so_mau=len(rows),nguon=Counter(x["nguon"] for x in rows),
                           loai=Counter(x["loai"] for x in rows),nhom=len({x["nhom"] for x in rows}),
                           nhieu_luot=sum(len(questions(x))>1 for x in rows))
    save("thong-ke.json",stats)
    save("kiem-tra-chat-luong.json",quality)
    save("nguon-du-lieu.json",[
        dict(id="thehos",tac_gia="Nhóm 6",phien_ban="v2"),
        dict(id="huggingface",url="https://huggingface.co/datasets/"+ngoai.DATASET,tac_gia="hungnm",
             giay_phep="Apache-2.0 theo thẻ dataset",sha256=hashlib.sha256(hf_path.read_bytes()).hexdigest()),
        dict(id="kaggle",url="https://www.kaggle.com/datasets/"+ngoai.KAGGLE_ID,tac_gia="Phuc Nguyen, Dao Thong",
             giay_phep="CC BY-NC-SA 4.0 https://creativecommons.org/licenses/by-nc-sa/4.0/",
             thay_doi="Lọc, sửa câu kết, chuyển sang nhãn nghiệp vụ. Nghiên cứu phi thương mại.",
             sha256=hashlib.sha256(csv_path.read_bytes()).hexdigest())])


if __name__ == "__main__":
    csv_path, hf_path = ngoai.nguon_tren_kaggle(Path("/kaggle/input"), sys.argv[2] if len(sys.argv)>2 else "")
    chuan_bi(csv_path,hf_path,Path(sys.argv[1]))
