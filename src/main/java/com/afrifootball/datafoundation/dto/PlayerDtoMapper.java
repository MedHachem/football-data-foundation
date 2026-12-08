package com.afrifootball.datafoundation.dto;

import java.util.List;

import com.afrifootball.datafoundation.entity.Player;

/** Shared Player -> DTO mapping, used by every service that returns player data. */
public final class PlayerDtoMapper {

    private PlayerDtoMapper() {
    }

    public static PlayerSummaryDto toSummary(Player p) {
        return new PlayerSummaryDto(
                p.getId(),
                p.getFirstName(),
                p.getLastName(),
                p.getDisplayName(),
                p.getNationality().getIso3Code(),
                p.getNationality().getName(),
                p.getPrimaryPosition() != null ? p.getPrimaryPosition().getCode() : null,
                p.getPrimaryPosition() != null ? p.getPrimaryPosition().getName() : null,
                p.isRetired(),
                p.isSynthetic(),
                p.getVerificationStatus());
    }

    public static PlayerDetailDto toDetail(Player p, List<String> aliases) {
        return new PlayerDetailDto(
                p.getId(),
                p.getFirstName(),
                p.getLastName(),
                p.getDisplayName(),
                p.getDateOfBirth(),
                p.getDateOfBirthConfidence(),
                p.getGender(),
                p.getNationality().getIso3Code(),
                p.getNationality().getName(),
                p.getSecondaryNationality() != null ? p.getSecondaryNationality().getIso3Code() : null,
                p.getPrimaryPosition() != null ? p.getPrimaryPosition().getCode() : null,
                p.getPrimaryPosition() != null ? p.getPrimaryPosition().getName() : null,
                p.getHeightCm() != null ? p.getHeightCm().intValue() : null,
                p.isRetired(),
                p.isSynthetic(),
                p.getVerificationStatus(),
                aliases);
    }
}
