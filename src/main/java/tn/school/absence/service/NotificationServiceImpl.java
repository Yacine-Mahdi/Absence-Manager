package tn.school.absence.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import tn.school.absence.entity.LeaveRequest;

/** S2-12 will replace this with real persistence/mail dispatch. */
@Service
public class NotificationServiceImpl implements NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    @Override
    public void requestCancelled(LeaveRequest request) {
        log.info("request cancelled notification requestId={} userId={}", request.getId(),
                request.getUser() == null ? null : request.getUser().getId());
    }

    @Override
    public void requestReceived(LeaveRequest request) {
        log.info("request received notification requestId={}", request.getId());
    }

    @Override
    public void decisionMade(LeaveRequest request) {
        log.info("decision notification requestId={}", request.getId());
    }
}
