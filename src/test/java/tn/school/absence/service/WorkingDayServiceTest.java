package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

import tn.school.absence.entity.Holiday;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.service.WorkingDayService;

public class WorkingDayServiceTest {
     // 1. On simule (mock) le repository : aucun accès réel à la base.
    private final HolidayRepository holidays=mock( HolidayRepository.class);
    // On injecte ce mock dans le service à tester (injection par constructeur).
    private final WorkingDayService workingDayService=new WorkingDayService(holidays);
    // fct pour pouvoir creer un férié comme celui qui serait lu en base.
    private static Holiday holiday(int y, int m, int d) {
    Holiday h = new Holiday();
    h.setHolidayDate(LocalDate.of(y, m, d));
    return h;
}
    @Test void LeaHas4WorkingDays_2ndScenario(){
        var start = LocalDate.of(2027, 8, 9);
        var end = LocalDate.of(2027, 8, 13);
       // 2. On définit le comportement du mock (stubbing) :
        //    "Quand on demande les fériés du 09/08 au 13/08, retourne le 13/08".
        when(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end))
        .thenReturn(List.of(holiday(2027, 8, 13)));
        // 3. On exécute la méthode à tester et On vérifie le résultat : 5 jours de semaine - le férié du 13/08 = 4.
        assertEquals(4,workingDayService.countWorkingDays(start, end));
        // 5. On vérifie que le repository a été appelé avec la période exacte.
        verify(holidays).findByHolidayDateBetweenOrderByHolidayDateAsc(start, end);
    }
    @Test void KarimHas3WorkingDays_2ndScenario(){
        var start = LocalDate.of(2027, 8, 6);
        var end = LocalDate.of(2027, 8, 10);
        when(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end))
                .thenReturn(List.of());

        assertEquals(3, workingDayService.countWorkingDays(start, end));
        verify(holidays).findByHolidayDateBetweenOrderByHolidayDateAsc(start, end);
    }
    @Test void PaulHas9WorkingDays_3rdscenario() {
        var start = LocalDate.of(2027, 8, 9);
        var end = LocalDate.of(2027, 8, 20);
        when(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end))
                .thenReturn(List.of(holiday(2027, 8, 13)));
        //13/08/2027 holiday
        assertEquals(9, workingDayService.countWorkingDays(start, end));
    }
    @Test void SoniaHas4WorkingDays_3rdscenario() {
        var start = LocalDate.of(2027, 7, 28);
        var end = LocalDate.of(2027, 8, 2);
        when(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end))
                .thenReturn(List.of());
        assertEquals(4, workingDayService.countWorkingDays(start, end));
    }
    @Test void July2027Has22WorkingDays(){
        var start = LocalDate.of(2027, 7, 1);
        var end = LocalDate.of(2027, 7, 31);
        when(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end))
                .thenReturn(List.of(holiday(2027, 7, 25)));
        assertEquals(22, workingDayService.countWorkingDays(start, end));
    }
     @Test void endBeforeStartIsRejectedWithoutQuery() {
        assertThrows(
            IllegalArgumentException.class,() -> workingDayService.countWorkingDays(LocalDate.of(2027, 8, 10), LocalDate.of(2027, 8, 9)));
        verifyNoInteractions(holidays);
    }
}
