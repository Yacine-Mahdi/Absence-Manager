package tn.school.absence.web.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tn.school.absence.service.WorkingDayService;
import tn.school.absence.web.dto.ApiError;
import tn.school.absence.web.dto.WorkingDayResponse;

@RestController
@RequestMapping("/api")
public class WorkingDayController {

    private final WorkingDayService workingDayService;

    public WorkingDayController(WorkingDayService workingDayService){
        this.workingDayService=workingDayService;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiError> badRequest(IllegalArgumentException e) {
    // Prépare une réponse HTTP 400 (badRequest) et mets dedans un nouvel objet ApiError
    //     avec le type 'VALIDATION' et le texte de l'erreur (e.getMessage())"
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION", e.getMessage()));
    }

    @GetMapping("/working-days") // Complete URL -> /api/working-days
    public WorkingDayResponse getWorkingDays(
            @RequestParam  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start, // Récupère ?start=2027-08-09 automatiquement en LocalDate !
            @RequestParam  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end    // Récupère &end=2027-08-13 automatiquement en LocalDate !
    )
    {
    return new WorkingDayResponse( workingDayService.countWorkingDays(start, end));
    }
}
