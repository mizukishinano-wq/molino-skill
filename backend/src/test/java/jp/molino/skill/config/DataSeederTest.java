package jp.molino.skill.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import jp.molino.skill.skill.SkillRepository;
import jp.molino.skill.staff.Staff;
import jp.molino.skill.staff.StaffRepository;
import jp.molino.skill.staff.StaffService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

/** 空の DB に Flyway でテーブルを作り、見本データを入れたときの内容を確かめる（DB を作り直したときと同じ流れ）。 */
@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:seeder;MODE=PostgreSQL")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(DataSeeder.class)
class DataSeederTest {
    @Autowired
    private DataSeeder seeder;
    @Autowired
    private StaffRepository staffs;
    @Autowired
    private SkillRepository skills;

    @Test
    void いつ作っても新人の見本が3人いる() {
        List<String> newcomers = staffs.findAll().stream()
                .filter(staff -> StaffService.isNewcomer(staff.getJoinDate()))
                .map(Staff::getName)
                .toList();
        assertThat(newcomers).containsExactlyInAnyOrder("伊藤葵", "中村結衣", "小林翔");
    }

    @Test
    void 新人の習熟度の更新日は入店日より後になる() {
        for (Staff staff : staffs.findAll()) {
            if (!StaffService.isNewcomer(staff.getJoinDate())) {
                continue;
            }
            assertThat(skills.findByStaffId(staff.getId())).isNotEmpty()
                    .allSatisfy(skill -> assertThat(skill.getUpdatedOn()).isAfter(staff.getJoinDate()));
        }
    }

    @Test
    void 二回起動しても見本データが増えない() {
        long staffCount = staffs.count();
        long skillCount = skills.count();
        seeder.run();
        assertThat(staffCount).isEqualTo(9);
        assertThat(staffs.count()).isEqualTo(staffCount);
        assertThat(skills.count()).isEqualTo(skillCount);
    }
}
