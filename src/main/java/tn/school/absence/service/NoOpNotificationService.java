package tn.school.absence.service;

import org.springframework.stereotype.Service;
import tn.school.absence.entity.LeaveRequest;

@Service
public class NoOpNotificationService implements NotificationService {
    @Override
    public void requestReceived(LeaveRequest request) {
        // S2-12 will send the real notification
    }

    @Override
    public void decisionMade(LeaveRequest request) {
        // S2-12 will send the real notification
    }
}