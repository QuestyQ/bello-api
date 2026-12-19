package dev.bello.api.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import dev.bello.api.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Week 1 acceptance test for the Shift API (see docs/specs/week-1-shift-api.md).
 *
 * <p>It tests only the HTTP contract (URLs, JSON, status codes), so it doesn't depend on
 * your class names. Remove {@code @Disabled} when you start implementing, and don't change
 * the assertions to make them pass. If you think the contract is wrong, change the spec
 * first and record why in a decision note.
 *
 * <p>Each test uses a fresh random user, so tests don't see each other's data.
 */
@Disabled("Week 1: remove this line when you start implementing the Shift API")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9/unused-in-tests")
class ShiftApiAcceptanceTest {

    @Autowired
    MockMvcTester mvc;

    private static JwtRequestPostProcessor user(String subject) {
        return jwt().jwt(token -> token.subject(subject));
    }

    private static String newUser() {
        return "user-" + UUID.randomUUID();
    }

    private static String shiftJson(String title, String startsAt, String endsAt) {
        return """
            {
              "title": "%s",
              "startsAt": "%s",
              "endsAt": "%s",
              "timeZone": "Europe/Dublin",
              "status": "CONFIRMED",
              "notes": "Bring badge"
            }
            """.formatted(title, startsAt, endsAt);
    }

    private String createShift(String owner, String title, String startsAt, String endsAt) {
        MvcTestResult result = mvc.post().uri("/api/shifts")
            .with(user(owner))
            .contentType(MediaType.APPLICATION_JSON)
            .content(shiftJson(title, startsAt, endsAt))
            .exchange();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        String location = result.getResponse().getHeader("Location");
        assertThat(location).isNotNull().contains("/api/shifts/");
        return location.substring(location.indexOf("/api/shifts/"));
    }

    // ---- Create ---------------------------------------------------------------------

    @Test
    void createReturns201WithLocationAndBody() {
        String owner = newUser();

        MvcTestResult result = mvc.post().uri("/api/shifts")
            .with(user(owner))
            .contentType(MediaType.APPLICATION_JSON)
            .content(shiftJson("Early shift", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z"))
            .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().containsHeader("Location");
        assertThat(result).bodyJson().extractingPath("$.id").isNotNull();
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Early shift");
        assertThat(result).bodyJson().extractingPath("$.startsAt").isEqualTo("2027-01-05T08:00:00Z");
        assertThat(result).bodyJson().extractingPath("$.endsAt").isEqualTo("2027-01-05T16:00:00Z");
        assertThat(result).bodyJson().extractingPath("$.timeZone").isEqualTo("Europe/Dublin");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("CONFIRMED");
        assertThat(result).bodyJson().extractingPath("$.createdAt").isNotNull();
        assertThat(result).bodyJson().extractingPath("$.updatedAt").isNotNull();
    }

    @Test
    void responsesNeverExposeTheOwner() {
        MvcTestResult result = mvc.post().uri("/api/shifts")
            .with(user(newUser()))
            .contentType(MediaType.APPLICATION_JSON)
            .content(shiftJson("Early shift", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z"))
            .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().doesNotHavePath("$.ownerId");
    }

    @Test
    void offsetTimestampsAreNormalisedToUtc() {
        MvcTestResult result = mvc.post().uri("/api/shifts")
            .with(user(newUser()))
            .contentType(MediaType.APPLICATION_JSON)
            .content(shiftJson("Late shift", "2027-07-05T15:00:00+01:00", "2027-07-05T23:00:00+01:00"))
            .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().extractingPath("$.startsAt").isEqualTo("2027-07-05T14:00:00Z");
        assertThat(result).bodyJson().extractingPath("$.endsAt").isEqualTo("2027-07-05T22:00:00Z");
    }

    // ---- Auth -----------------------------------------------------------------------

    @Test
    void requestsWithoutATokenAreRejectedWith401() {
        assertThat(mvc.get().uri("/api/shifts?from=2027-01-01T00:00:00Z&to=2027-01-31T00:00:00Z"))
            .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void healthEndpointIsPublic() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatus(HttpStatus.OK);
    }

    // ---- Validation -----------------------------------------------------------------

    @Test
    void invalidBodyReturnsProblemDetailWithFieldErrors() {
        MvcTestResult result = mvc.post().uri("/api/shifts")
            .with(user(newUser()))
            .contentType(MediaType.APPLICATION_JSON)
            .content(shiftJson("  ", "2027-01-05T16:00:00Z", "2027-01-05T08:00:00Z"))
            .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(400);
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray()
            .contains("title", "endsAt");
    }

    @Test
    void shiftsLongerThan24HoursAreRejected() {
        assertThat(mvc.post().uri("/api/shifts")
                .with(user(newUser()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(shiftJson("Marathon", "2027-01-05T08:00:00Z", "2027-01-06T08:00:01Z")))
            .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unknownTimeZoneIsRejected() {
        String body = shiftJson("Early shift", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z")
            .replace("Europe/Dublin", "Mars/Olympus_Mons");

        MvcTestResult result = mvc.post().uri("/api/shifts")
            .with(user(newUser()))
            .contentType(MediaType.APPLICATION_JSON)
            .content(body)
            .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray().contains("timeZone");
    }

    @Test
    void malformedJsonReturns400NotServerError() {
        assertThat(mvc.post().uri("/api/shifts")
                .with(user(newUser()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"title\": "))
            .hasStatus(HttpStatus.BAD_REQUEST);
    }

    // ---- Read -----------------------------------------------------------------------

    @Test
    void ownerCanReadTheirShift() {
        String owner = newUser();
        String path = createShift(owner, "Early shift", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z");

        MvcTestResult result = mvc.get().uri(path).with(user(owner)).exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Early shift");
    }

    @Test
    void otherUsersGet404NotForbidden() {
        String path = createShift(newUser(), "Private", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z");

        assertThat(mvc.get().uri(path).with(user(newUser()))).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void unknownIdReturns404ProblemDetail() {
        MvcTestResult result = mvc.get().uri("/api/shifts/" + UUID.randomUUID())
            .with(user(newUser()))
            .exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    // ---- List by range --------------------------------------------------------------

    @Test
    void listReturnsOnlyOwnOverlappingShiftsSortedByStart() {
        String owner = newUser();
        createShift(owner, "Late", "2027-01-10T14:00:00Z", "2027-01-10T22:00:00Z");
        createShift(owner, "Overnight into range", "2027-01-09T22:00:00Z", "2027-01-10T06:00:00Z");
        createShift(owner, "Before range", "2027-01-08T08:00:00Z", "2027-01-08T16:00:00Z");
        createShift(owner, "Ends exactly at range start", "2027-01-09T16:00:00Z", "2027-01-10T00:00:00Z");
        createShift(newUser(), "Someone else's", "2027-01-10T08:00:00Z", "2027-01-10T16:00:00Z");

        MvcTestResult result = mvc.get()
            .uri("/api/shifts?from=2027-01-10T00:00:00Z&to=2027-01-11T00:00:00Z")
            .with(user(owner))
            .exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$[*].title").asArray()
            .containsExactly("Overnight into range", "Late");
    }

    @Test
    void listRequiresFromAndTo() {
        assertThat(mvc.get().uri("/api/shifts").with(user(newUser()))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void listRejectsRangesOver92Days() {
        assertThat(mvc.get()
                .uri("/api/shifts?from=2027-01-01T00:00:00Z&to=2027-04-04T00:00:00Z")
                .with(user(newUser())))
            .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void listRejectsToBeforeFrom() {
        assertThat(mvc.get()
                .uri("/api/shifts?from=2027-02-01T00:00:00Z&to=2027-01-01T00:00:00Z")
                .with(user(newUser())))
            .hasStatus(HttpStatus.BAD_REQUEST);
    }

    // ---- Update ---------------------------------------------------------------------

    @Test
    void putReplacesTheShift() {
        String owner = newUser();
        String path = createShift(owner, "Early shift", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z");

        MvcTestResult result = mvc.put().uri(path)
            .with(user(owner))
            .contentType(MediaType.APPLICATION_JSON)
            .content(shiftJson("Moved shift", "2027-01-05T10:00:00Z", "2027-01-05T18:00:00Z"))
            .exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Moved shift");
        assertThat(result).bodyJson().extractingPath("$.startsAt").isEqualTo("2027-01-05T10:00:00Z");
    }

    @Test
    void otherUsersCannotUpdate() {
        String path = createShift(newUser(), "Mine", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z");

        assertThat(mvc.put().uri(path)
                .with(user(newUser()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(shiftJson("Hijacked", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z")))
            .hasStatus(HttpStatus.NOT_FOUND);
    }

    // ---- Delete ---------------------------------------------------------------------

    @Test
    void deleteReturns204AndTheShiftIsGone() {
        String owner = newUser();
        String path = createShift(owner, "Cancelled", "2027-01-05T08:00:00Z", "2027-01-05T16:00:00Z");

        assertThat(mvc.delete().uri(path).with(user(owner))).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(mvc.get().uri(path).with(user(owner))).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.delete().uri(path).with(user(owner))).hasStatus(HttpStatus.NOT_FOUND);
    }
}
