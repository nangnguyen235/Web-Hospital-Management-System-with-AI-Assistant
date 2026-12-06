package vn.nhom6.his.trolyai.agent.dto;

public enum GoiYChat {
    TIM_LICH("Tìm lịch khám"), LICH_CUA_TOI("Xem lịch của tôi"), XEM_VE("Xem vé"),
    THANH_TOAN("Thanh toán khám"), DOI_LICH("Đổi lịch"), HUY_LICH("Hủy lịch"),
    GOI_Y_KHOA("Tôi nên khám khoa nào"), LICH_THEO_KHOA("");

    public final String nhan;

    GoiYChat(String nhan) {
        this.nhan = nhan;
    }
}
