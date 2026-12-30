package tn.school.absence.service;

import tn.school.absence.entity.LeaveRequest;

public interface NotificationService {
    void requestReceived(LeaveRequest request);

    void decisionMade(LeaveRequest request);

    void requestCancelled(LeaveRequest request);
}