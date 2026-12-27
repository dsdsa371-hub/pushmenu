package dev.smetanik.pushmenu;

import java.util.regex.Pattern;

/**
 * Ищет грубые оскорбления. Мягкие слова (рак, нуб, бот, лох, клоун, крыса,
 * дурак, ез и т.п.) в список специально не входят и не подсвечиваются.
 */
public final class BadWords {
    private static final Pattern BAD = Pattern.compile("(?<![а-я])(?:"
            // мат
            + "(?:на|по|ни|о|а)?ху(?:й|я|е|ю|и)[а-я]*"
            + "|[а-я]*пизд[а-я]*"
            + "|(?:за|вы|у|въ|отъ|разъ|съ|на|по|до|про|долбо|долба)?[её]б(?:а|у|и|л|н|ы|щ)[а-я]*"
            + "|(?:долбо|у|мудо)[её]б[а-я]*"
            + "|бля(?:д[а-я]*|ть)?(?![а-я])"
            // оскорбления
            + "|сук(?:а|и|у|ой)|суч(?:ка|ара|ий)[а-я]*"
            + "|муд(?:ак|ил|азв)[а-я]*"
            + "|г[ао]ндон[а-я]*"
            + "|п[ие]д(?:о|а)?р(?:а|ы|у|ом|ас|ила|ик)?[а-я]{0,3}|педик[а-я]*"
            + "|шлюх[а-я]*"
            + "|даун(?:а|у|ы|ом|ов|ич|ы)?(?![а-я])"
            + "|дебил[а-я]*|дегенерат[а-я]*|ублюд[а-я]*|мраз[ьи][а-я]*|тварь|твари|чмо(?![а-я])|аутист[а-я]*"
            + ")");

    private static final String LATIN = "aeopcxyk";
    private static final String CYRILLIC = "аеорсхук";

    public static boolean isBad(String message) {
        if (!Modules.HIGHLIGHT.enabled) return false;
        for (String word : message.toLowerCase().replace('ё', 'е').split("\\s+")) {
            // латинские буквы-двойники меняем только в русских словах, ники не трогаем
            if (word.matches(".*[а-я].*")) {
                for (int i = 0; i < LATIN.length(); i++) {
                    word = word.replace(LATIN.charAt(i), CYRILLIC.charAt(i));
                }
            }
            if (BAD.matcher(word).find()) return true;
        }
        return false;
    }
}
