package fr.thefortressofthieves.dynamictooltips;

import java.util.regex.Pattern;

final class TooltipValueTokens {
    static final int MAX_KEYS = 8;
    static final int MAX_KEY_LENGTH = 64;
    static final String PREFIX = "[[TFOT:VALUE:";
    static final Pattern KEY = Pattern.compile("[a-zA-Z0-9_]{1,64}");
    static final Pattern TOKEN = Pattern.compile("\\[\\[TFOT:VALUE:([a-zA-Z0-9_]{1,64})\\]\\]");

    static boolean validKey(String key) { return key != null && KEY.matcher(key).matches(); }

    private TooltipValueTokens() {}
}
