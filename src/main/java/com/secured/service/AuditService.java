package com.secured.service;

import com.secured.dao.AuditLogDAO;
import com.secured.model.AuditLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.util.List;

public class AuditService {

    private static final Logger logger = LoggerFactory.getLogger(AuditService.class);
    private static AuditService instance;
    private final AuditLogDAO dao;
    private final String hostName;

    private AuditService() throws Exception {
        this.dao = new AuditLogDAO();
        this.hostName = resolveHostName();
    }

    public static synchronized AuditService getInstance() throws Exception {
        if (instance == null) instance = new AuditService();
        return instance;
    }

    public void log(int userId, String action, String details, String status) {
        try {
            AuditLog entry = new AuditLog();
            entry.setUserId(userId);
            entry.setAction(action);
            entry.setDetails(details);
            entry.setIpAddress(hostName);
            entry.setStatus(status);
            dao.save(entry);
        } catch (Exception e) {
            logger.error("falha ao gravar auditoria [{}]", action, e);
        }
    }

    public List<AuditLog> getLogsForUser(int userId) throws Exception {
        return dao.findByUserId(userId);
    }

    public List<AuditLog> getAllLogs() throws Exception {
        return dao.findAll();
    }

    private String resolveHostName() {
        try { return InetAddress.getLocalHost().getHostName(); }
        catch (Exception e) { return "localhost"; }
    }
}
