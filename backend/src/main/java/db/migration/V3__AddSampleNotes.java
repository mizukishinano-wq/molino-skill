package db.migration;

import java.sql.PreparedStatement;
import java.util.Map;
import jp.molino.skill.config.SampleNotes;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * すでに見本のスタッフがいる DB（デモ）に、見本のコメントを足す。Flyway が1つの DB につき1回だけ実行する。
 * コメントが空のスタッフにだけ入れるので、利用者が書いたコメントは上書きしない。
 * 新しく作る DB では、この時点ではまだスタッフがいないので何もせず、DataSeeder が同じコメントを入れる。
 * 文章は SampleNotes の1か所で管理したいので、SQL ファイルではなく Java で書いている。
 */
public class V3__AddSampleNotes extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        String sql = "UPDATE staffs SET note = ? WHERE name = ? AND (note IS NULL OR note = '')";
        try (PreparedStatement statement = context.getConnection().prepareStatement(sql)) {
            for (Map.Entry<String, String> sample : SampleNotes.NOTES.entrySet()) {
                statement.setString(1, sample.getValue());
                statement.setString(2, sample.getKey());
                statement.executeUpdate();
            }
        }
    }
}
