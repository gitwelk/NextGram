package dev.nextgram.plugin.host;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Semver implements Comparable<Semver> {

    private static final Pattern VERSION = Pattern.compile(
            "^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)"
                    + "(?:-([0-9A-Za-z.-]+))?(?:\\+([0-9A-Za-z.-]+))?$");

    private final int major;
    private final int minor;
    private final int patch;
    private final String preRelease;

    private Semver(int major, int minor, int patch, String preRelease) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
        this.preRelease = preRelease;
    }

    public static Semver parse(String value) {
        if (value == null) {
            return null;
        }
        Matcher matcher = VERSION.matcher(value.trim());
        if (!matcher.matches()) {
            return null;
        }
        try {
            return new Semver(
                    Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3)),
                    matcher.group(4)
            );
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static boolean isVersion(String value) {
        return parse(value) != null;
    }

    public static boolean matchesRange(String version, String range) {
        Semver parsed = parse(version);
        if (parsed == null || range == null) {
            return false;
        }
        String trimmed = range.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        for (String alternative : trimmed.split("\\|\\|")) {
            if (matchesSingleRange(parsed, alternative.trim())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidRange(String range) {
        if (range == null || range.trim().isEmpty()) {
            return false;
        }
        for (String alternative : range.trim().split("\\|\\|")) {
            String trimmed = alternative.trim();
            if (trimmed.isEmpty()) {
                return false;
            }
            for (String part : trimmed.split("\\s+")) {
                String value = part;
                for (String operator : new String[]{">=", "<=", ">", "<", "=", "^", "~"}) {
                    if (value.startsWith(operator)) {
                        value = value.substring(operator.length()).trim();
                        break;
                    }
                }
                if (!value.equals("*") && parse(value) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean matchesSingleRange(Semver version, String range) {
        if (range.isEmpty() || range.equals("*")) {
            return true;
        }
        String[] parts = range.split("\\s+");
        if (parts.length == 0) {
            return false;
        }
        for (String part : parts) {
            if (!matchesPart(version, part)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesPart(Semver version, String part) {
        String operator = "=";
        String value = part;
        for (String candidate : new String[]{">=", "<=", ">", "<", "="}) {
            if (part.startsWith(candidate)) {
                operator = candidate;
                value = part.substring(candidate.length()).trim();
                break;
            }
        }
        if (value.startsWith("^")) {
            Semver base = parse(value.substring(1));
            if (base == null) {
                return false;
            }
            Semver upper = base.major > 0
                    ? new Semver(base.major + 1, 0, 0, null)
                    : new Semver(0, base.minor + 1, 0, null);
            return version.compareTo(base) >= 0 && version.compareTo(upper) < 0;
        }
        if (value.startsWith("~")) {
            Semver base = parse(value.substring(1));
            if (base == null) {
                return false;
            }
            Semver upper = new Semver(base.major, base.minor + 1, 0, null);
            return version.compareTo(base) >= 0 && version.compareTo(upper) < 0;
        }
        Semver target = parse(value);
        if (target == null) {
            return false;
        }
        int comparison = version.compareTo(target);
        switch (operator) {
            case ">=":
                return comparison >= 0;
            case "<=":
                return comparison <= 0;
            case ">":
                return comparison > 0;
            case "<":
                return comparison < 0;
            default:
                return comparison == 0;
        }
    }

    public int major() {
        return major;
    }

    public int minor() {
        return minor;
    }

    public int patch() {
        return patch;
    }

    @Override
    public int compareTo(Semver other) {
        int result = Integer.compare(major, other.major);
        if (result == 0) {
            result = Integer.compare(minor, other.minor);
        }
        if (result == 0) {
            result = Integer.compare(patch, other.patch);
        }
        if (result == 0) {
            result = comparePreRelease(preRelease, other.preRelease);
        }
        return result;
    }

    private static int comparePreRelease(String left, String right) {
        if (left == null && right == null) {
            return 0;
        }
        if (left == null) {
            return 1;
        }
        if (right == null) {
            return -1;
        }
        String[] a = left.split("\\.");
        String[] b = right.split("\\.");
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            if (i >= a.length) {
                return -1;
            }
            if (i >= b.length) {
                return 1;
            }
            String x = a[i];
            String y = b[i];
            boolean xNumeric = x.matches("\\d+");
            boolean yNumeric = y.matches("\\d+");
            int result;
            if (xNumeric && yNumeric) {
                result = compareNumeric(x, y);
            } else if (xNumeric) {
                result = -1;
            } else if (yNumeric) {
                result = 1;
            } else {
                result = x.compareTo(y);
            }
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    private static int compareNumeric(String left, String right) {
        String a = stripLeadingZeros(left);
        String b = stripLeadingZeros(right);
        int length = Integer.compare(a.length(), b.length());
        return length != 0 ? length : a.compareTo(b);
    }

    private static String stripLeadingZeros(String value) {
        int index = 0;
        while (index < value.length() - 1 && value.charAt(index) == '0') {
            index++;
        }
        return value.substring(index);
    }

    @Override
    public String toString() {
        return String.format(Locale.US, "%d.%d.%d%s", major, minor, patch, preRelease != null ? "-" + preRelease : "");
    }
}
