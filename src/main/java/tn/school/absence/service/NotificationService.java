package tn.school.absence.service;

import tn.school.absence.entity.LeaveRequest;

public interface NotificationService {
    void requestCancelled(LeaveRequest request);
}
