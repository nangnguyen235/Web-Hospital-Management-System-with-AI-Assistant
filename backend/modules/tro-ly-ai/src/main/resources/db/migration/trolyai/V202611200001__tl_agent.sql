-- Module TroLyAi: trợ lý sức khỏe một agent gọi công cụ (BR-23 viết lại 2026-11-20; mo-hinh-du-lieu.md mục 2.6).
-- Xóa hội thoại của chatbot cũ (người dùng cho phép 2026-11-20): định dạng tin nhắn cũ không có thẻ, nhật ký công cụ.
-- KHÔNG sửa file đã chạy; thay đổi sau thêm file V mới (modular-monolith.md mục 4).

DELETE FROM `tl_tin_nhan`;
DELETE FROM `tl_hoi_thoai`;

-- Memory của phiên: {"hoSoId": …, "khoaId": …, "bacSiId": …} — hồ sơ đã kiểm sở hữu; không chứa họ tên, CCCD.
ALTER TABLE `tl_hoi_thoai` ADD COLUMN `ngu_canh` text NULL AFTER `so_thu_tu_lon_nhat`;

-- Thẻ hiện kèm câu trả lời (chỉ id và dữ liệu công khai) + nhật ký kiểm toán công cụ (tên, trạng thái, ms).
ALTER TABLE `tl_tin_nhan` ADD COLUMN `the` text NULL AFTER `la_tro_ly`;
ALTER TABLE `tl_tin_nhan` ADD COLUMN `cong_cu` text NULL AFTER `the`;
