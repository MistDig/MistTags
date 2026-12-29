import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.DurationParser;
import com.mistdig.misttags.format.MiniMessageSanitizer;

public final class TagInputSmokeTest {
    public static void main(String[] args) {
        String normalized = MiniMessageSanitizer.toSafeString("<foo>anim:pulse").trim();
        require(AnimationSpec.fromInput(normalized) != null, "Normalize before checking the animation marker");
        require("STAFF".equals(MiniMessageSanitizer.plainText("<red>ST</red>&lAFF")), "Validate rendered text");
        require("VIP".equals(MiniMessageSanitizer.toSafeString("<click:run_command:'/say hi'>VIP</click>")),
                "Strip an interactive tag and its closing token");
        require(!MiniMessageSanitizer.toLegacy("<hover:show_text:'hello'>VIP</hover>").contains("hello"),
                "Use cosmetic rendering");
        String gradient = MiniMessageSanitizer.toLegacy("<gradient:#ff0000:#0000ff>VIP</gradient>");
        require(gradient.contains("§x§f§f§0§0§0§0") && gradient.contains("§x§0§0§0§0§f§f"),
                "Legacy gradient must retain both RGB endpoints");
        String reset = MiniMessageSanitizer.toLegacy("&lA&cB");
        require(reset.contains("§lA§cB"), "Legacy color must reset bold");
        require(DurationParser.parse("99999999999999999999w") == null, "Reject duration overflow");
        require(DurationParser.parse("1h30m").toMinutes() == 90, "Keep combined duration units");
        System.out.println("Tag input smoke tests passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
