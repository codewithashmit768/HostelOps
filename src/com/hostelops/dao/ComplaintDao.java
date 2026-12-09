package com.hostelops.dao;

import com.hostelops.model.Complaint;
import com.hostelops.model.ComplaintUpdate;

import java.util.List;
import java.util.Map;

public interface ComplaintDao extends Repository<Complaint> {

    List<Complaint> findByStudent(int studentId);

    List<Complaint> findByAssignee(int staffId);

    /** OPEN, ASSIGNED or IN_PROGRESS complaints. */
    List<Complaint> findActive();

    void addUpdate(ComplaintUpdate update);

    List<ComplaintUpdate> findUpdates(int complaintId);

    /** category -> number of complaints (GROUP BY query in JDBC). */
    Map<String, Integer> countByCategory();

    /** status -> number of complaints. */
    Map<String, Integer> countByStatus();
}
