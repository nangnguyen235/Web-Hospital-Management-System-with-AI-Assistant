package vn.nhom6.his.shared.kernel;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Trang dữ liệu trả cho frontend: {items, totalCount, page (từ 1), pageSize} — KHÔNG trả Page của Spring. */
public record PageResponse<T>(List<T> items, long totalCount, int page, int pageSize) {

    /** Đổi từng phần tử của trang kết quả sang DTO. */
    public static <E, T> PageResponse<T> tu(Page<E> trang, PhanTrang pt, Function<? super E, ? extends T> doi) {
        return cua(trang.getContent().stream().<T>map(doi).toList(), trang, pt);
    }

    /** Dùng danh sách DTO đã đổi sẵn (vd đổi cả danh sách một lần), lấy tổng số dòng từ trang kết quả. */
    public static <T> PageResponse<T> cua(List<T> items, Page<?> trang, PhanTrang pt) {
        return new PageResponse<>(items, trang.getTotalElements(), pt.page(), pt.pageSize());
    }
}
