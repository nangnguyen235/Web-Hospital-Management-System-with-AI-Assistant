package vn.nhom6.his;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Kiểm ranh giới module bằng Spring Modulith (modular-monolith.md mục 2.2): không vòng phụ thuộc, không chạm package
 * nội bộ của module khác. Sinh sơ đồ module (PlantUML) vào target/spring-modulith-docs cho báo cáo.
 */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(HisApplication.class);

    @Test
    void ranhGioiModuleHopLe() {
        modules.verify();
    }

    /** 6 module nghiệp vụ + thống kê (his-app) + 2 module mở contracts, shared — thêm/bớt module là phải sửa rule. */
    @Test
    void du9Module() {
        assertThat(modules.stream().map(m -> m.getIdentifier().toString()))
                .containsExactlyInAnyOrder("danhmuc", "nguoidung", "lichkham", "hosobenhan", "vienphi", "trolyai",
                        "thongke", "contracts", "shared");
    }

    @Test
    void sinhSoDoModule() {
        new Documenter(modules).writeModulesAsPlantUml().writeIndividualModulesAsPlantUml();
    }
}
