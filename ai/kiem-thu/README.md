# Đo tốc độ trên máy local ngày 02/01/2027

Mô hình TheHos Q4_K_M từ tháng 11, E5 ONNX, Docker 2 CPU, 2 GiB, tắt mạng. [Kịch bản đo](do_toc_do.py) dùng 10 câu thủ tục với 6 tin lịch sử cố định, nhiệt độ 0 và tối đa 256 token. Mỗi hàng đo trực tiếp một thành phần Python. Thời gian chat chỉ tính lượt sinh đầu, chưa qua HTTP, Java, CSDL hoặc vòng gọi công cụ thứ hai.

| Chỉ số | Cấu hình cũ | Làm nóng và tăng chờ khóa |
|---|---:|---:|
| Khởi động dịch vụ | 10,0 s | 39,9 s |
| Yêu cầu đầu tiên sau khởi động | 28,38 s | 9,26 s |
| P50 / P95 của 10 lượt tuần tự tiếp theo | 3,65 / 6,07 s | 3,29 / 5,68 s |
| Yêu cầu bị bỏ khi gửi theo nhóm 2 | 5/10 | 0/10 |
| Yêu cầu bị bỏ khi gửi theo nhóm tối đa 3 | 6/10 | 0/10 |
| P50 của lượt thành công khi gửi theo nhóm tối đa 3 | 2,84 s | 6,37 s |
| Truy xuất đúng mục hướng dẫn trong top 3 | 10/10 | 10/10 |
| P50 tìm tài liệu | 4,2 ms | 18,8 ms |

Dịch vụ nạp trước 1.012 token của phần cố định trong KV cache. Đặt `HIS_AI_PROMPT=` để tắt. `HIS_AI_GIAY_CHO_KHOA` mặc định là 10 giây thay cho 2 giây, vẫn giới hạn bởi thời gian còn lại của backend. Chờ lâu hơn giảm số yêu cầu bị bỏ nhưng cũng có thể làm tăng độ trễ. Các phân vị chỉ tính lượt thành công. Với mẫu nhỏ và tải CPU thay đổi, chưa thể kết luận mức cải thiện cho chat tự do nói chung hoặc VPS. Cần đo lại với GGUF mới và thêm câu ngoài nhóm thủ tục.

## Đọc báo cáo

[Bộ lệnh chạy thử](../README.md#đo-riêng-trên-máy-local) ghi vào `ai/output/`. Mỗi lượt gồm số thứ tự câu trong `CAU`, thời gian tổng, thời gian chờ khóa, thời gian chuẩn bị, số token và tên công cụ mà mô hình đề xuất. Lượt hết hạn có trường `loi`. Tệp không chứa câu hỏi thật của người dùng.

Bộ đo cố tình gửi thẳng câu hỏi vào mô hình để cô lập chi phí suy luận. Ở ứng dụng, backend kiểm tra cấp cứu trước, rồi đối chiếu toàn câu với chín nhóm hướng dẫn. Nếu tìm đúng tài liệu công khai, mục và đoạn văn, backend có thể trả thẳng kèm nguồn. Các câu ghép và trường hợp thiếu đoạn phù hợp tiếp tục vào vòng agent. Tỷ lệ tìm đúng mục không đo chất lượng tư vấn hoặc độ trễ từ giao diện.
