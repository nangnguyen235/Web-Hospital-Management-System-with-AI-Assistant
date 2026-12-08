-- Hội thoại cũ có thể chứa câu hỏi về nhiều người nên vẫn thuộc tài khoản.
ALTER TABLE tl_hoi_thoai
    ADD COLUMN ho_so_id BIGINT NULL,
    ADD COLUMN ho_so_dang_mo BIGINT GENERATED ALWAYS AS
        (CASE WHEN trang_thai = 'DANG_MO' THEN ho_so_id END) STORED,
    ADD UNIQUE KEY uq_tl_tai_khoan_ho_so_mo (tai_khoan_id, ho_so_dang_mo);
