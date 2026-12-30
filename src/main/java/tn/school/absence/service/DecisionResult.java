package tn.school.absence.service;

import org.springframework.http.HttpStatus;

public record DecisionResult(HttpStatus status, Object body) {
}