package fr.rctarascon.platform.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.api.SeasonTeamSummary;
import fr.rctarascon.platform.organization.internal.application.OrganizationAuditSupport;
import fr.rctarascon.platform.organization.internal.application.OrganizationQueryService;
import fr.rctarascon.platform.organization.internal.application.SeasonService;
import fr.rctarascon.platform.organization.internal.domain.BirthYearRange;
import fr.rctarascon.platform.organization.internal.domain.SeasonEntity;
import fr.rctarascon.platform.organization.internal.domain.SeasonTeamEntity;
import fr.rctarascon.platform.organization.internal.domain.TeamEntity;
import fr.rctarascon.platform.organization.internal.infrastructure.ClubFunctionRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.InvalidRequestException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class OrganizationServiceUnitTests {

    private SeasonRepository seasonRepository;
    private SeasonTeamRepository seasonTeamRepository;
    private ClubFunctionRepository clubFunctionRepository;
    private OrganizationAuditSupport auditSupport;
    private OrganizationQueryService queryService;
    private SeasonService seasonService;

    @BeforeEach
    void setUp() {
        seasonRepository = mock(SeasonRepository.class);
        seasonTeamRepository = mock(SeasonTeamRepository.class);
        clubFunctionRepository = mock(ClubFunctionRepository.class);
        auditSupport = mock(OrganizationAuditSupport.class);
        queryService = new OrganizationQueryService(seasonRepository, seasonTeamRepository, clubFunctionRepository);
        seasonService = new SeasonService(seasonRepository, seasonTeamRepository, auditSupport);
    }

    @Test
    void findEligibleSeasonTeamsHandlesNullableBoundsMultipleMatchesAndInactiveEntries() {
        UUID seasonId = UUID.randomUUID();
        SeasonEntity season = seasonWithId(seasonId, "2026-2027", SeasonStatus.ACTIVE);

        TeamEntity u14 = teamWithId(UUID.randomUUID(), "U14", true);
        TeamEntity u16 = teamWithId(UUID.randomUUID(), "U16", true);
        TeamEntity seniors = teamWithId(UUID.randomUUID(), "Seniors", true);
        TeamEntity openMin = teamWithId(UUID.randomUUID(), "Cadets+", true);
        TeamEntity openMax = teamWithId(UUID.randomUUID(), "Ecole", true);
        TeamEntity inactiveAssocTeam = teamWithId(UUID.randomUUID(), "DisabledAssoc", true);
        TeamEntity inactivePermTeam = teamWithId(UUID.randomUUID(), "DisabledPerm", false);

        SeasonTeamEntity stU14 = seasonTeamWithId(UUID.randomUUID(), season, u14, (short) 2012, (short) 2013, true);
        SeasonTeamEntity stU16 = seasonTeamWithId(UUID.randomUUID(), season, u16, (short) 2010, (short) 2012, true);
        SeasonTeamEntity stSeniors = seasonTeamWithId(UUID.randomUUID(), season, seniors, null, null, true);
        SeasonTeamEntity stOpenMin = seasonTeamWithId(UUID.randomUUID(), season, openMin, (short) 2012, null, true);
        SeasonTeamEntity stOpenMax = seasonTeamWithId(UUID.randomUUID(), season, openMax, null, (short) 2011, true);
        SeasonTeamEntity stInactiveAssoc =
                seasonTeamWithId(UUID.randomUUID(), season, inactiveAssocTeam, (short) 2010, (short) 2015, false);
        SeasonTeamEntity stInactivePerm =
                seasonTeamWithId(UUID.randomUUID(), season, inactivePermTeam, (short) 2010, (short) 2015, true);

        when(seasonTeamRepository.findAllBySeasonIdWithDetails(seasonId, false))
                .thenReturn(List.of(stU14, stU16, stSeniors, stOpenMin, stOpenMax, stInactiveAssoc, stInactivePerm));

        List<SeasonTeamSummary> matches = queryService.findEligibleSeasonTeams(seasonId, 2012);

        assertThat(matches)
                .extracting(SeasonTeamSummary::teamName)
                .containsExactly("U14", "U16", "Seniors", "Cadets+");
    }

    @Test
    void birthYearRangeValidatesBoundsAndOffset() {
        assertThatThrownBy(() -> BirthYearRange.validateBounds(2015, 2012))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> BirthYearRange.validateBounds(1899, 2012))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> BirthYearRange.validateBounds(2010, 2101))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> BirthYearRange.validateOffset(11))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> BirthYearRange.validateOffset(-11))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> BirthYearRange.shift((short) 2100, 1))
                .isInstanceOf(InvalidRequestException.class);
        assertThat(BirthYearRange.shift(null, 5)).isNull();
        assertThat(BirthYearRange.shift((short) 2012, 1)).isEqualTo((short) 2013);
    }

    @Test
    void createSeasonRejectsInvalidDatesAndCopiesActiveTeamsWithOffset() {
        assertThatThrownBy(() -> seasonService.createSeason(
                "2026-2027",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 1),
                null,
                null))
                .isInstanceOf(InvalidRequestException.class);

        UUID sourceSeasonId = UUID.randomUUID();
        SeasonEntity sourceSeason = seasonWithId(sourceSeasonId, "2025-2026", SeasonStatus.ACTIVE);
        TeamEntity u14 = teamWithId(UUID.randomUUID(), "U14", true);
        TeamEntity seniors = teamWithId(UUID.randomUUID(), "Seniors", true);
        SeasonTeamEntity sourceU14 = seasonTeamWithId(UUID.randomUUID(), sourceSeason, u14, (short) 2012, (short) 2013, true);
        SeasonTeamEntity sourceSeniors = seasonTeamWithId(UUID.randomUUID(), sourceSeason, seniors, null, null, true);

        when(seasonRepository.existsByName("2026-2027")).thenReturn(false);
        when(seasonRepository.existsById(sourceSeasonId)).thenReturn(true);
        when(seasonTeamRepository.findAllBySeasonIdWithDetails(sourceSeasonId, false))
                .thenReturn(List.of(sourceU14, sourceSeniors));
        when(seasonRepository.saveAndFlush(any(SeasonEntity.class))).thenAnswer(invocation -> {
            SeasonEntity entity = invocation.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
            return entity;
        });

        var created = seasonService.createSeason(
                "  2026-2027  ",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30),
                sourceSeasonId,
                1);

        assertThat(created.name()).isEqualTo("2026-2027");
        assertThat(created.status()).isEqualTo(SeasonStatus.PREPARATION);

        ArgumentCaptor<SeasonTeamEntity> captor = ArgumentCaptor.forClass(SeasonTeamEntity.class);
        verify(seasonTeamRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        List<SeasonTeamEntity> copied = captor.getAllValues();
        assertThat(copied.get(0).getBirthYearMin()).isEqualTo((short) 2013);
        assertThat(copied.get(0).getBirthYearMax()).isEqualTo((short) 2014);
        assertThat(copied.get(1).getBirthYearMin()).isNull();
        assertThat(copied.get(1).getBirthYearMax()).isNull();
    }

    @Test
    void patchSeasonRejectsDirectActivationOrArchiveAndArchivedModifications() {
        UUID prepId = UUID.randomUUID();
        SeasonEntity prep = seasonWithId(prepId, "2026-2027", SeasonStatus.PREPARATION);
        when(seasonRepository.findById(prepId)).thenReturn(Optional.of(prep));

        assertThatThrownBy(() -> seasonService.updateSeason(prepId, null, null, null, SeasonStatus.ACTIVE))
                .isInstanceOf(BusinessConflictException.class);
        assertThatThrownBy(() -> seasonService.updateSeason(prepId, null, null, null, SeasonStatus.ARCHIVED))
                .isInstanceOf(BusinessConflictException.class);

        UUID archivedId = UUID.randomUUID();
        SeasonEntity archived = seasonWithId(archivedId, "2024-2025", SeasonStatus.ARCHIVED);
        when(seasonRepository.findById(archivedId)).thenReturn(Optional.of(archived));

        assertThatThrownBy(() -> seasonService.updateSeason(archivedId, "2024-2025b", null, null, null))
                .isInstanceOf(BusinessConflictException.class);

        verify(auditSupport, never()).record(eq("SEASON_ACTIVATED"), any(), any(), any());
    }

    private static SeasonEntity seasonWithId(UUID id, String name, SeasonStatus status) {
        SeasonEntity entity = new SeasonEntity(
                name,
                LocalDate.of(2025, 9, 1),
                LocalDate.of(2026, 6, 30),
                status,
                Instant.now());
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    private static TeamEntity teamWithId(UUID id, String name, boolean active) {
        TeamEntity entity = new TeamEntity(name, null, active, Instant.now());
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    private static SeasonTeamEntity seasonTeamWithId(
            UUID id,
            SeasonEntity season,
            TeamEntity team,
            Short min,
            Short max,
            boolean active) {
        SeasonTeamEntity entity = new SeasonTeamEntity(season, team, min, max, active, Instant.now());
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
