package service;

import exception.CEVMSException;

import java.util.List;

/**
 * Contract for report generators (used by ReportService implementations).
 */
public interface Reportable {

    String getReportTitle();

    String[] getColumnHeaders();

    List<String[]> generateRows() throws CEVMSException;
}
