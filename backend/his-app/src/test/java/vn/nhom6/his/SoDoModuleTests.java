package vn.nhom6.his;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Sơ đồ module sinh từ phụ thuộc THẬT trong mã (thay sơ đồ hình sao của {@code Documenter}: mọi module đều trỏ vào
 * {@code contracts} nên quan hệ thật giữa các module bị che). Cạnh A → B khi lớp của module A dùng lớp trong
 * {@code vn.nhom6.his.contracts.<b>}: lớp đích là {@code *IntegrationEvent} thì là cạnh <b>nghe</b> (nét đứt), còn lại
 * là cạnh <b>gọi</b> (nét liền). Ghi {@code target/so-do/module.mmd} (Mermaid) cho báo cáo; CI lưu thành artifact.
 */
class SoDoModuleTests {

    private static final String GOC = "vn.nhom6.his.";

    /** Module nào dùng contracts của module khác — phải khớp pom của từng module (modular-monolith.md mục 2.1). */
    private static final Map<String, Set<String>> MA_TRAN = Map.of(
            "danhmuc", Set.of(),
            "nguoidung", Set.of("danhmuc", "lichkham", "hosobenhan"),
            "lichkham", Set.of("danhmuc", "nguoidung", "vienphi", "hosobenhan"),
            "hosobenhan", Set.of("danhmuc", "nguoidung", "lichkham", "vienphi"),
            "vienphi", Set.of(),
            "trolyai", Set.of("danhmuc", "nguoidung", "lichkham", "hosobenhan"));

    @Test
    void sinhSoDoVaKhopMaTran() throws IOException {
        JavaClasses lop = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("vn.nhom6.his");
        Map<String, Set<String>> goi = new TreeMap<>();
        Map<String, Set<String>> nghe = new TreeMap<>();
        for (JavaClass c : lop) {
            String a = moduleCua(c.getPackageName());
            if (a == null) {
                continue;
            }
            for (Dependency d : c.getDirectDependenciesFromSelf()) {
                JavaClass dich = d.getTargetClass().getBaseComponentType();
                String goiDich = dich.getPackageName();
                if (!goiDich.startsWith(GOC + "contracts.")) {
                    continue;
                }
                String b = goiDich.substring((GOC + "contracts.").length()).split("\\.")[0];
                if (b.equals(a)) {
                    continue;
                }
                (dich.getSimpleName().endsWith("IntegrationEvent") ? nghe : goi)
                        .computeIfAbsent(a, k -> new TreeSet<>()).add(b);
            }
        }

        ApplicationModules modules = ApplicationModules.of(HisApplication.class);
        Map<String, String> ten = modules.stream().collect(Collectors.toMap(
                m -> m.getIdentifier().toString(), ApplicationModule::getDisplayName));
        StringBuilder mmd = new StringBuilder("flowchart LR\n");
        ten.keySet().stream().sorted().filter(id -> !id.equals("contracts") && !id.equals("shared"))
                .forEach(id -> mmd.append("  ").append(id).append("[\"").append(ten.get(id)).append("\"]\n"));
        goi.forEach((a, ds) -> ds.forEach(b -> mmd.append("  ").append(a).append(" -->|gọi| ").append(b).append('\n')));
        nghe.forEach((a, ds) -> ds.forEach(b -> mmd.append("  ").append(a).append(" -.->|nghe| ").append(b).append('\n')));
        Path ra = Path.of("target", "so-do", "module.mmd");
        Files.createDirectories(ra.getParent());
        Files.writeString(ra, mmd, StandardCharsets.UTF_8);

        Map<String, Set<String>> thucTe = new TreeMap<>();
        for (String a : MA_TRAN.keySet()) {
            Set<String> hop = new TreeSet<>(goi.getOrDefault(a, Set.of()));
            hop.addAll(nghe.getOrDefault(a, Set.of()));
            thucTe.put(a, hop);
        }
        assertThat(thucTe).as("phụ thuộc thật giữa module (gọi ∪ nghe) phải đúng ma trận pom")
                .isEqualTo(new TreeMap<>(MA_TRAN.entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> new TreeSet<>(e.getValue())))));
        assertThat(ten.get("hosobenhan")).isEqualTo("Hồ sơ bệnh án");
    }

    /** Module của package nghiệp vụ, hoặc null với contracts, shared, gốc ứng dụng. */
    private static String moduleCua(String goi) {
        if (!goi.startsWith(GOC)) {
            return null;
        }
        String dau = goi.substring(GOC.length()).split("\\.")[0];
        return dau.equals("contracts") || dau.equals("shared") ? null : dau;
    }
}
