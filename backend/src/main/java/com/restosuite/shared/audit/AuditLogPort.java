package com.restosuite.shared.audit;

public interface AuditLogPort {

    void record(AuditCommand command);
}
