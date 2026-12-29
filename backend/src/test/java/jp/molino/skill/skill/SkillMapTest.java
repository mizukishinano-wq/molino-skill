package jp.molino.skill.skill;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import jp.molino.skill.config.DataSeeder;
import jp.molino.skill.staff.Staff;
import jp.molino.skill.staff.StaffRepository;
import jp.molino.skill.staff.StaffResponse;
import jp.molino.skill.staff.StaffService;
import jp.molino.skill.task.TaskRepository;
import jp.molino.skill.task.TaskResponse;
import jp.molino.skill.task.TaskService;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

/** 見本データを使って、スキルマップの内容と、DB への問い合わせの回数を確かめる。 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:skillmap;MODE=PostgreSQL",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({DataSeeder.class, SkillService.class, StaffService.class, TaskService.class})
class SkillMapTest {
    @Autowired
    private SkillService skillService;
    @Autowired
    private SkillRepository skills;
    @Autowired
    private StaffRepository staffs;
    @Autowired
    private TaskRepository tasks;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void 全マスが1件ずつ調べた結果と一致する() {
        for (boolean newcomersOnly : new boolean[] {false, true}) {
            for (String position : new String[] {null, "全て", "ドリンク", "8階", "存在しない"}) {
                assertMatchesDatabase(skillService.map(position, newcomersOnly), newcomersOnly);
            }
        }
    }

    @Test
    void 退職した人は表と人数に含めない() {
        Staff sato = staffs.findAll().stream().filter(staff -> staff.getName().equals("佐藤美咲")).findFirst().orElseThrow();
        long before = capableCount("生ビール");
        sato.setActive(false);
        staffs.saveAndFlush(sato);

        SkillMapResponse map = skillService.map(null, false);
        assertThat(map.staffs()).extracting(StaffResponse::name).doesNotContain("佐藤美咲", "渡辺修");
        assertThat(map.cells()).noneMatch(cell -> cell.staffId().equals(sato.getId()));
        assertThat(capableCount("生ビール")).isEqualTo(before - 1);
    }

    @Test
    void 問い合わせは人数や仕事の数に関係なく3回で済む() {
        entityManager.flush();
        entityManager.clear();
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        skillService.map(null, false);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(3);
    }

    private long capableCount(String taskName) {
        return skillService.map(null, false).tasks().stream()
                .filter(task -> task.name().equals(taskName)).findFirst().orElseThrow().capableCount();
    }

    /** 1マスずつ DB から取った値（以前の作り方）を正解として比べる。 */
    private void assertMatchesDatabase(SkillMapResponse map, boolean newcomersOnly) {
        assertThat(map.staffs()).hasSize(newcomersOnly ? 3 : 8);
        List<SkillMapResponse.Cell> expected = new ArrayList<>();
        LocalDate latest = null;
        for (TaskResponse task : map.tasks()) {
            assertThat(tasks.existsById(task.id())).isTrue();
            long capable = 0;
            for (StaffResponse staff : map.staffs()) {
                Skill skill = skills.findByStaffIdAndTaskId(staff.id(), task.id()).orElse(null);
                if (skill == null) {
                    continue;
                }
                expected.add(new SkillMapResponse.Cell(staff.id(), task.id(), skill.getLevel()));
                capable += skill.getLevel() >= 2 ? 1 : 0;
                latest = latest == null || skill.getUpdatedOn().isAfter(latest) ? skill.getUpdatedOn() : latest;
            }
            assertThat(task.capableCount()).isEqualTo(capable);
        }
        assertThat(map.cells()).containsExactlyElementsOf(expected);
        assertThat(map.updatedOn()).isEqualTo(latest == null ? "" : latest.toString());
    }
}
