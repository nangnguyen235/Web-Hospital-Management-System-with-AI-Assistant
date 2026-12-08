Cách tắt chat tự do trên EC2

Mình đã kiểm tra máy chủ. Hiện HIS_AI_CHAT_TU_DO=true. Từ cửa sổ terminal đã đăng nhập EC2, bạn làm lần lượt:
1. Vào thư mục triển khai:
   cd /opt/his
2. Chuyển công tắc sang false:
   sed -i 's/^HIS_AI_CHAT_TU_DO=.*/HIS_AI_CHAT_TU_DO=false/' .env
3. Áp dụng cấu hình cho backend:
   docker compose up -d --no-deps backend
4. Kiểm tra giá trị backend đã nhận:
   docker compose exec -T backend printenv HIS_AI_CHAT_TU_DO
   Kết quả cần thấy là false.