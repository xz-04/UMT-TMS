package my.umt.tms.controller;

import java.util.List;
import my.umt.tms.service.ScheduleService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/drivers")
@PreAuthorize("hasRole('TRANSPORT_OFFICER')")
public class ScheduleController {
    private final ScheduleService schedules;

    public ScheduleController(ScheduleService schedules) {
        this.schedules = schedules;
    }

    @GetMapping
    List<ScheduleService.DriverSchedule> list() {
        return schedules.schedules();
    }

    @PutMapping("/leave/{leaveID}")
    List<ScheduleService.Job> updateLeave(@PathVariable("leaveID") String leaveID,
            @RequestBody ScheduleService.Leave leave) {
        return schedules.updateLeave(leaveID, leave);
    }

    @PostMapping("/{driverID}/leave")
    List<ScheduleService.Job> leave(@PathVariable("driverID") String driverID,
            @RequestBody ScheduleService.Leave leave) {
        return schedules.markUnavailable(driverID, leave);
    }
}
