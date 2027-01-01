package repository;

import exception.DataAccessException;
import java.util.List;
import model.AttendanceRecord;
import util.IdGenerator;

public class AttendanceRepository extends FileRepository<AttendanceRecord> {
    public AttendanceRepository() {
        super("attendance.txt", 
        AttendanceRecord::fromFileString,
        AttendanceRecord::toFileString,
        AttendanceRecord::getId
        );
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_ATTENDANCE);
    }

    public List<AttendanceRecord> findByRegistrationId(String registrationId) throws DataAccessException {
        if (registrationId == null || registrationId.isBlank()) {
            return List.of();
        }
        return findBy(attendancerecord -> registrationId.equals(attendancerecord.getRegistrationId()));
    }
}
