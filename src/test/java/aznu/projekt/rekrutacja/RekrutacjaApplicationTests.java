package aznu.projekt.rekrutacja;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import io.camunda.client.CamundaClient;
import io.camunda.client.api.response.ProcessInstanceEvent;
import io.camunda.process.test.api.CamundaAssert;
import io.camunda.process.test.api.CamundaProcessTestContext;
import io.camunda.process.test.api.CamundaSpringProcessTest;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.Map;

import static io.camunda.process.test.api.CamundaAssert.*;
import static io.camunda.process.test.api.assertions.UserTaskSelectors.*;

@SpringBootTest
@CamundaSpringProcessTest
class RekrutacjaApplicationTests {

    @Autowired
    private CamundaClient client;
    @Autowired
    private CamundaProcessTestContext processTestContext;
    private ProcessInstanceEvent processInstance;

    @BeforeEach
    void initProcess() {
        CamundaAssert.setAssertionTimeout(Duration.ofSeconds(30));
        processInstance = client
                .newCreateInstanceCommand()
                .bpmnProcessId("Rekrutacja")
                .latestVersion()
                .send()
                .join();
        assertThat(processInstance).isActive();
    }

    @AfterEach
    void isCompletedTest() {
        assertThat(processInstance).isCompleted();
    }

    @Test
    void perfectCandidateAvailabilityTimeout() {
        perfectCandidate();
        availability("Timeout");
    }

    @Test
    void uncertainCandidateApprovedByHrAvailabilityError() {
        uncertainCandidate();
        appealReview(Reviewer.HR, true);
        recieveResultWithoutAppeal(true);
        availability("Error");
    }

    @Test
    void uncertainCandidateApprovedByItAvailabilityLate() {
        uncertainCandidate();
        appealReview(Reviewer.IT, true);
        recieveResultWithoutAppeal(true);
        availability("Late");
    }

    @Test
    void uncertainCandidateRejectedByHrWithoutAppeal() {
        uncertainCandidate();
        appealReview(Reviewer.HR, false);
        recieveResultWithoutAppeal(false);
    }

    @Test
    void uncertainCandidateRejectedByItAppealRejectedByHr() {
        uncertainCandidate();
        appealReview(Reviewer.IT, false);
        recieveResultAndAppeal();
        appealReview(Reviewer.HR_APPEAL, false);
        recieveAppealReview(false);
    }

    @Test
    void uncertainCandidateRejectedByHrAppealApprovedByItAvailabilityDefault() {
        uncertainCandidate();
        appealReview(Reviewer.HR, false);
        recieveResultAndAppeal();
        appealReview(Reviewer.IT_APPEAL, true);
        recieveAppealReview(true);
        availability("");
    }

    @Test
    void candidateRejectedWithoutAppeal() {
        tooDemandingCandidate();
        recieveResultWithoutAppeal(false);
    }

    @Test
    void candidateRejectedAndAppealRejectedByHr() {
        tooDemandingCandidate();
        recieveResultAndAppeal();
        appealReview(Reviewer.HR_APPEAL, false);
        recieveAppealReview(false);
    }

    @Test
    void candidateRejectedAndAppealApprovedByItAvailabilityLate() {
        tooInexperiencedCandidate();
        recieveResultAndAppeal();
        appealReview(Reviewer.IT_APPEAL, true);
        recieveAppealReview(true);
        availability("Late");
    }

    void perfectCandidate() {
        assertThatUserTask(byTaskName("Złożenie podania")).isCreated();
        Map<String, Object> variables = Map.of(
                "podanie", Map.of(
                        "imie", "Daniel",
                        "nazwisko", "Nowak",
                        "wynagrodzenie", 7000,
                        "staz", 4,
                        "umiejetnosci", "Java"
                )
        );
        processTestContext.completeUserTask(byTaskName("Złożenie podania"), variables);


        assertThatUserTask(byTaskName("Odebranie decyzji")).isCreated();
        assertThat(processInstance).hasVariableSatisfies("decyzja",
                Map.class, decyzja -> {
                    Assertions.assertThat(decyzja.get("czyPozytywna")).isEqualTo(Boolean.TRUE);
                });
        processTestContext.completeUserTask(byTaskName("Odebranie decyzji"));
    }

    void tooDemandingCandidate() {
        assertThatUserTask(byTaskName("Złożenie podania")).isCreated();
        Map<String, Object> variables = Map.of(
                "podanie", Map.of(
                        "imie", "Daniel",
                        "nazwisko", "Nowak",
                        "wynagrodzenie", 11000,
                        "staz", 4,
                        "umiejetnosci", "Java",
                        "nrSprawy", "12345"
                )
        );
        processTestContext.completeUserTask(byTaskName("Złożenie podania"), variables);
    }

    void tooInexperiencedCandidate() {
        assertThatUserTask(byTaskName("Złożenie podania")).isCreated();
        Map<String, Object> variables = Map.of(
                "podanie", Map.of(
                        "imie", "Daniel",
                        "nazwisko", "Nowak",
                        "wynagrodzenie", 5000,
                        "staz", 1,
                        "umiejetnosci", "Java",
                        "nrSprawy", "12345"
                )
        );
        processTestContext.completeUserTask(byTaskName("Złożenie podania"), variables);
    }

    void uncertainCandidate() {
        assertThatUserTask(byTaskName("Złożenie podania")).isCreated();
        Map<String, Object> variables = Map.of(
                "podanie", Map.of(
                        "imie", "Daniel",
                        "nazwisko", "Nowak",
                        "wynagrodzenie", 9000,
                        "staz", 3,
                        "umiejetnosci", "Java",
                        "nrSprawy", "12345"
                )
        );
        processTestContext.completeUserTask(byTaskName("Złożenie podania"), variables);
    }

    void recieveResultWithoutAppeal(boolean isPositive) {
        assertThatUserTask(byTaskName("Odebranie decyzji")).isCreated();
        assertThat(processInstance).hasVariableSatisfies("decyzja",
                Map.class, decyzja -> {
                    Assertions.assertThat(decyzja.get("czyPozytywna")).isEqualTo(isPositive);
                });
        Map<String, Object> decisionVariables = Map.of(
                "odwolanie", Map.of(
                        "czyOdwolanie", false
                )
        );
        if (isPositive) {
            processTestContext.completeUserTask(byTaskName("Odebranie decyzji"));
        } else {
            processTestContext.completeUserTask(byTaskName("Odebranie decyzji"), decisionVariables);
        }
    }

    void recieveResultAndAppeal() {
        assertThatUserTask(byTaskName("Odebranie decyzji")).isCreated();
        assertThat(processInstance).hasVariableSatisfies("decyzja",
                Map.class, decyzja -> {
                    Assertions.assertThat(decyzja.get("czyPozytywna")).isEqualTo(false);
                });
        Map<String, Object> decisionVariables = Map.of(
                "odwolanie", Map.of(
                        "czyOdwolanie", true
                )
        );
        processTestContext.completeUserTask(byTaskName("Odebranie decyzji"), decisionVariables);


        assertThatUserTask(byTaskName("Złożenie odwołania")).isCreated();
        Map<String, Object> appealVariables = Map.of(
                "odwolanie", Map.of(
                        "czyOdwolanie", true,
                        "uzasadnienie", "Mam certyfikat Java i jestem wart każdego grosza."
                )
        );
        processTestContext.completeUserTask(byTaskName("Złożenie odwołania"), appealVariables);


        assertThat(processInstance).isWaitingForMessage("analiza-req-msg");
    }

    void recieveAppealReview(boolean isPositive) {
        assertThatUserTask(byTaskName("Odebranie decyzji o odwołaniu")).isCreated();
        assertThat(processInstance).hasVariableSatisfies("decyzja",
                Map.class, decyzja -> {
                    Assertions.assertThat(decyzja.get("czyPozytywna")).isEqualTo(isPositive);
                });
        processTestContext.completeUserTask(byTaskName("Odebranie decyzji o odwołaniu"));
    }

    void appealReview(Reviewer reviewer, Boolean isPositive) {
        Reviewer opposite = reviewer.opposite();
        String decision = isPositive ? "Przekonałeś nas" : "To wciąż nie jest wystarczające";
        assertThatUserTask(byTaskName(reviewer.toString())).isCreated();
        assertThatUserTask(byTaskName(opposite.toString())).isCreated();
        Map<String, Object> reviewVariables = Map.of(
                "decyzja", Map.of(
                        "czyPozytywna", isPositive,
                        "uzasadnienie", decision
                )
        );
        processTestContext.completeUserTask(byTaskName(reviewer.toString()), reviewVariables);
        assertThatUserTask(byTaskName(reviewer.toString())).isCompleted();
        assertThatUserTask(byTaskName(opposite.toString())).isCanceled();

    }

    void availability(String controller) {
        Map<String, Object> availabilityErrorVariable = Map.of(
                "dostepnosc", Map.of(
                        "termin", -5
                )
        );
        Map<String, Object> availabilityCorrectVariable = Map.of(
                "dostepnosc", Map.of(
                        "termin", 5
                )
        );
        Map<String, Object> availabilitTooLateVariable = Map.of(
                "dostepnosc", Map.of(
                        "termin", 14
                )
        );
        String timeoutRespone = "Przykro mi. Z uwagi na brak odpowiedzi jesteśmy zmuszeni wycofać naszą ofertę";
        String positiveResponse = "Gratulujemy i do zobaczenia w biurze";
        String negativeResponse = "Przykro mi. Z uwagi na długi zbyt długi czas oczekiwania, jesteśmy zmuszeni wycofać naszą ofertę";

        assertThatUserTask(byTaskName("Złożenie dostępności")).isCreated();
        switch (controller) {
            case "Timeout" -> {
                processTestContext.increaseTime(Duration.ofSeconds(130));
                assertThatUserTask(byTaskName("Odebranie ostatecznego wyniku")).isCreated();
                assertThat(processInstance).hasVariableSatisfies("dostepnosc",
                        Map.class, dostepnosc -> {
                            Assertions.assertThat(dostepnosc.get("rozpatrzenie")).isEqualTo(timeoutRespone);
                        });
            }
            case "Error" -> {
                processTestContext.completeUserTask(byTaskName("Złożenie dostępności"), availabilityErrorVariable);
                assertThat(processInstance).hasVariableSatisfies("blad",
                        Boolean.class, blad -> {
                            Assertions.assertThat(blad).isTrue();
                        });
                processTestContext.completeUserTask(byTaskName("Złożenie dostępności"), availabilityCorrectVariable);
                assertThatUserTask(byTaskName("Odebranie ostatecznego wyniku")).isCreated();
                assertThat(processInstance).hasVariableSatisfies("dostepnosc",
                        Map.class, dostepnosc -> {
                            Assertions.assertThat(dostepnosc.get("rozpatrzenie")).isEqualTo(positiveResponse);
                        });
            }
            case "Late" -> {
                processTestContext.completeUserTask(byTaskName("Złożenie dostępności"), availabilitTooLateVariable);
                assertThatUserTask(byTaskName("Odebranie ostatecznego wyniku")).isCreated();
                assertThat(processInstance).hasVariableSatisfies("dostepnosc",
                        Map.class, dostepnosc -> {
                            Assertions.assertThat(dostepnosc.get("rozpatrzenie")).isEqualTo(negativeResponse);
                        });
            }
            default -> {
                processTestContext.completeUserTask(byTaskName("Złożenie dostępności"), availabilityCorrectVariable);
                assertThatUserTask(byTaskName("Odebranie ostatecznego wyniku")).isCreated();
                assertThat(processInstance).hasVariableSatisfies("dostepnosc",
                        Map.class, dostepnosc -> {
                            Assertions.assertThat(dostepnosc.get("rozpatrzenie")).isEqualTo(positiveResponse);
                        });
            }
        }
        processTestContext.completeUserTask(byTaskName("Odebranie ostatecznego wyniku"));
    }


}
