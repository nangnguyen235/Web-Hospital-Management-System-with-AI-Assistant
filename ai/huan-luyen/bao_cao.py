"""Đối chứng trên cùng câu hỏi, báo cáo từ dự đoán thật."""
import csv
import html
import json
import platform
import shutil
import sys
import time
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import openpyxl
import psutil
import sklearn
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, confusion_matrix, precision_recall_fscore_support
from sklearn.pipeline import make_pipeline

import danh_gia as dg
from huan_luyen import doc_cau_hinh, doc_jsonl, ghi_json

NONE = "khong_goi_cong_cu"


def features(row):
    return " | ".join(m["content"] for m in row["messages"] if m["role"]=="user")


def target(row):
    messages = row["messages"]
    last = max(i for i,m in enumerate(messages) if m["role"]=="user")
    assistant = messages[last+1]
    if assistant["role"]!="assistant":
        raise ValueError("Lượt trả lời không hợp lệ")
    calls = assistant.get("tool_calls")
    return calls[0]["function"]["name"] if calls else NONE


def baseline(train,test):
    start = time.perf_counter()
    model = make_pipeline(TfidfVectorizer(ngram_range=(1,2),sublinear_tf=True),
                          LogisticRegression(max_iter=500,random_state=42,class_weight="balanced"))
    model.fit([features(x) for x in train],[target(x) for x in train])
    fit = time.perf_counter()-start
    start = time.perf_counter()
    preds = model.predict([features(x) for x in test]).tolist()
    return preds,dict(giay=time.perf_counter()-start,giay_train=fit,
                      rss_mb=psutil.Process().memory_info().rss/2**20,so_cau=len(test))


def score(test,preds):
    if len(preds)!=len(test):
        raise ValueError("Thiếu dự đoán")
    y,p,multi = [],[],[]
    for x,pred in zip(test,preds):
        if x.get("mong_doi") is None:
            continue
        label = x["mong_doi"].get("cong_cu")
        if isinstance(label,list):
            multi.append(pred in [k or NONE for k in label])
        else:
            y.append(label or NONE)
            p.append(pred)
    labels = sorted(set(y))
    pr,rec,f1,_ = precision_recall_fscore_support(y,p,labels=labels,average="macro",zero_division=0)
    return dict(n=len(y),accuracy=accuracy_score(y,p),precision=pr,recall=rec,f1=f1,
                n_multi=len(multi),acc_multi=float(np.mean(multi)) if multi else None),y,p


def predict(text):
    _,tools,ok = dg.tach(text)
    if not ok or ("<tool_call>" in text and not tools):
        return "loi_json"
    return tools[0][0] if tools else NONE


def savefig(out,name):
    plt.tight_layout()
    for ext in ("png","svg"):
        plt.savefig(out/f"{name}.{ext}",dpi=160,bbox_inches="tight")
    plt.close()


def report(ch,only_ml=False):
    src,tmp = Path(ch["du_lieu"]),Path(ch["tam"])
    out = tmp/("bao-cao-ml" if only_ml else "bao-cao")
    fig,data,params = [out/k for k in ("bieu-do","so-lieu","tham-so")]
    for d in [fig,data,params]:
        d.mkdir(parents=True,exist_ok=True)
    for name in ("thong-ke.json","kiem-tra-chat-luong.json","nguon-du-lieu.json","test.jsonl"):
        shutil.copyfile(src/name,data/name)
    train,test = [doc_jsonl(src/(name+".jsonl")) for name in ("train","test")]
    if ch["thu_nhanh"]:
        test = test[:6]
    # Cùng checkpoint đã bao gồm dấu vân tay của mã, cấu hình và cả ba tập.
    cache = tmp/"tfidf.json"
    if cache.exists():
        result = json.loads(cache.read_text(encoding="utf8"))
        ml,perf = result["pred"],result["perf"]
    else:
        ml,perf = baseline(train,test)
        ghi_json(cache,{"pred":ml,"perf":perf})
    models = {"TF-IDF":ml}
    res = [{"model":"TF-IDF",**perf}]
    details = [{"model":"TF-IDF","index":i,"pred":p} for i,p in enumerate(ml)]
    ghi_json(params/"tfidf.json",dict(ngram_range=[1,2],class_weight="balanced",sublinear_tf=True,max_iter=500,seed=42))
    ghi_json(params/"moi-truong.json",dict(python=platform.python_version(),platform=platform.platform(),
              numpy=np.__version__,sklearn=sklearn.__version__))
    book = openpyxl.Workbook()
    book.remove(book.active)
    sections = []

    def table(name,rows):
        if not rows:
            return
        keys = list(dict.fromkeys(k for row in rows for k in row))
        sheet = book.create_sheet(name)
        sections.append(f"<h2>{name}</h2><table>")
        with (data/(name+".csv")).open("w",encoding="utf-8-sig",newline="") as f:
            writer = csv.writer(f)
            for line in [keys]+[[row.get(k) for k in keys] for row in rows]:
                writer.writerow(line)
                sheet.append(line)
                if len(rows)<60:
                    sections.append("<tr>"+"".join("<td>"+html.escape(str(round(x,4) if isinstance(x,float) else x if x is not None else "—"))+"</td>" for x in line)+"</tr>")
        sections.append("</table>")

    llm = []
    if not only_ml:
        info = json.loads((tmp/"ket-qua-train.json").read_text(encoding="utf8"))
        history = info.pop("lich_su")
        ghi_json(params/"thehos.json",dict(**ch,seed=42,ket_qua=info))
        ghi_json(params/"qwen-goc.json",dict(model=ch["mo_hinh_goc"],max_new_tokens=256,do_sample=False,repetition_penalty=1.1))
        table("lich-su-train",history)
        for k in ("loss","eval_loss","learning_rate"):
            points = [(x["step"],x[k]) for x in history if k in x]
            if points:
                plt.plot(*zip(*points))
                plt.xlabel("Bước")
                plt.ylabel(k)
                savefig(fig,k)
        for name,folder,file in [("Qwen","qwen-goc","ket-qua-goc"),("TheHos","ban-giao","ket-qua-danh-gia")]:
            rows = doc_jsonl(tmp/folder/"tra-loi-kaggle.jsonl")
            if [x["cau_hoi"] for x in rows] != [dg.cau_hoi(x) for x in test]:
                raise ValueError("Khác bộ test")
            outputs = [x["tra_loi"] for x in rows]
            models[name] = [predict(x) for x in outputs]
            details += [dict(model=name,index=i,pred=models[name][i],**row) for i,row in enumerate(rows)]
            for mode in ("doc_lap","mo_phong_luat"):
                scores = [dg.cham_diem(x,dg.qua_backend(x,t) if mode=="mo_phong_luat" else t)
                          for x,t in zip(test,outputs)]
                for group in ("hoi_quy","moi"):
                    for metric in scores[0]:
                        vals = [s[metric] for x,s in zip(test,scores) if x["nguon"]==group and s[metric] is not None]
                        if vals:
                            llm.append(dict(model=name,che_do=mode,tap=group,chi_so=metric,n=len(vals),ty_le=sum(vals)/len(vals)))
            metrics = json.loads((tmp/(file+".json")).read_text(encoding="utf8"))
            res.append(dict(model=name,**{k:v for k,v in metrics.items() if k not in ("danh_gia","dat")}))
        table("chi-so-llm",llm)
    with (data/"du-doan.jsonl").open("w",encoding="utf8") as f:
        for row in details:
            print(json.dumps(row,ensure_ascii=False),file=f)
    summary = []
    for model,preds in models.items():
        for group in ("tat_ca","hoi_quy","moi"):
            ids = [i for i,x in enumerate(test) if group=="tat_ca" or x["nguon"]==group]
            if not ids or not any(test[i].get("mong_doi") for i in ids):
                continue
            scores,y,p = score([test[i] for i in ids],[preds[i] for i in ids])
            summary.append(dict(model=model,tap=group,**scores))
            if group=="tat_ca":
                labels = sorted(set(y+p))
                cm = confusion_matrix(y,p,labels=labels)
                plt.figure(figsize=(8,6))
                plt.imshow(cm,cmap="Blues")
                plt.xticks(range(len(labels)),labels,rotation=50,ha="right")
                plt.yticks(range(len(labels)),labels)
                for (i,j),n in np.ndenumerate(cm):
                    plt.text(j,i,str(n),ha="center",color="white" if n>cm.max()/2 else "black")
                plt.title(model+" · hàng thực tế, cột dự đoán")
                savefig(fig,"ma-tran-"+model)
    table("so-sanh",summary)
    table("hieu-nang",res)
    for k in ["giay","rss_mb"]:
        plt.bar(list(models),[r[k] for r in res])
        plt.ylabel(k+" · đo cả lô, khác tác vụ và thiết bị")
        savefig(fig,k)
    stats = json.loads((src/"thong-ke.json").read_text(encoding="utf8"))
    for field in ["nguon","loai"]:
        items = stats["train"][field]
        plt.figure(figsize=(8,6))
        plt.barh(list(items),list(items.values()))
        plt.title("Tập train · "+field)
        savefig(fig,field)
    plt.hist([len(features(x)) for x in train],bins=30)
    plt.xlabel("Độ dài câu hỏi (ký tự)")
    savefig(fig,"do-dai")
    for i,k in enumerate(["accuracy","precision","recall","f1"]):
        plt.bar(np.arange(len(models))+i*.2,[x[k] for x in summary if x["tap"]=="tat_ca"],.2,label=k)
    plt.xticks(np.arange(len(models))+.3,list(models))
    plt.ylim(0,1.15)
    plt.legend(ncol=4)
    savefig(fig,"so-sanh")
    book.save(out/"so-sanh.xlsx")
    images = "".join(f'<img width="560" src="bieu-do/{f.name}">' for f in sorted(fig.glob("*.png")))
    (out/"bao-cao.html").write_text('<meta charset="utf-8"><style>body{font:16px system-ui;margin:3%}td{padding:6px;border:1px solid #ddd}tr:first-child{background:#cff}</style>'
        '<h1>TheHos · thực nghiệm</h1>Macro trên nhãn đơn. ML chỉ phân loại. Thời gian cả lô và RAM tiến trình không đại diện cho VPS. Luật mô phỏng khác kiểm thử tích hợp.'
        +''.join(sections)+images,encoding="utf8")
    print(summary)
    dest = Path(ch["dau_ra"])
    dest.mkdir(exist_ok=True,parents=True)
    if "--preview" in sys.argv:
        return
    shutil.make_archive(str(dest/("tfidf-local" if only_ml else "thehos-ket-qua")),"zip",out)


if __name__=="__main__":
    report(doc_cau_hinh(sys.argv[1]),"--ml" in sys.argv)
