package fr.rctarascon.platform.organization.internal.domain;

import fr.rctarascon.platform.shared.web.InvalidRequestException;

public final class BirthYearRange {

    public static final int MIN_BIRTH_YEAR = 1900;
    public static final int MAX_BIRTH_YEAR = 2100;
    public static final int MIN_OFFSET = -10;
    public static final int MAX_OFFSET = 10;

    private BirthYearRange() {
    }

    public static void validateBirthYear(int birthYear, String fieldName) {
        if (birthYear < MIN_BIRTH_YEAR || birthYear > MAX_BIRTH_YEAR) {
            throw new InvalidRequestException(
                    fieldName + " must be between " + MIN_BIRTH_YEAR + " and " + MAX_BIRTH_YEAR + ".");
        }
    }

    public static void validateBounds(Integer birthYearMin, Integer birthYearMax) {
        if (birthYearMin != null) {
            validateBirthYear(birthYearMin, "birthYearMin");
        }
        if (birthYearMax != null) {
            validateBirthYear(birthYearMax, "birthYearMax");
        }
        if (birthYearMin != null && birthYearMax != null && birthYearMin > birthYearMax) {
            throw new InvalidRequestException("birthYearMin must be less than or equal to birthYearMax.");
        }
    }

    public static void validateOffset(int offset) {
        if (offset < MIN_OFFSET || offset > MAX_OFFSET) {
            throw new InvalidRequestException(
                    "birthYearOffset must be between " + MIN_OFFSET + " and " + MAX_OFFSET + ".");
        }
    }

    public static Short toShort(Integer value) {
        return value == null ? null : value.shortValue();
    }

    public static Integer toInteger(Short value) {
        return value == null ? null : value.intValue();
    }

    public static Short shift(Short value, int offset) {
        if (value == null) {
            return null;
        }
        int shifted = value + offset;
        validateBirthYear(shifted, "shifted birthYear");
        return (short) shifted;
    }

    public static boolean isEligible(SeasonTeamEntity seasonTeam, int birthYear) {
        if (!seasonTeam.isActive() || !seasonTeam.getTeam().isActive()) {
            return false;
        }
        Short min = seasonTeam.getBirthYearMin();
        Short max = seasonTeam.getBirthYearMax();
        return (min == null || birthYear >= min) && (max == null || birthYear <= max);
    }
}
