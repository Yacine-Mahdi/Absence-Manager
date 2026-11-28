package tn.school.absence.domain.calc;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Set;

public class CoverageCalculator {

    private final WorkingDayCalculator workingDayCalculator;
    public CoverageCalculator(WorkingDayCalculator calc){
        this.workingDayCalculator=calc;
    }
    public int presentCount(int teamSize,int absentOnDay){
        return teamSize-absentOnDay;
    }


    private int absentCountOn(Map<String,Set<LocalDate>> existingAbsences,LocalDate date){
        int count = 0;
        for (Set<LocalDate> dates: existingAbsences.values()) {
            if (dates != null && dates.contains(date)) {
                count++;
            }
        }
        return count;
    }

    public List<LocalDate> daysBelowMinimum(int teamSize,int minStaff, Map<String,Set<LocalDate>> existingAbsences, List<LocalDate> newRange){
        List<LocalDate> daysBelowMin=new ArrayList<>();
        for (LocalDate date:newRange)
        {
            if(workingDayCalculator.isWorkingDay(date))
            {
                int count=absentCountOn( existingAbsences, date);
                if (presentCount(teamSize, count+1)<minStaff) daysBelowMin.add(date);
            }
        }
        return daysBelowMin;
    }
}
