package my.umt.tms.controller;

import java.util.List;
import my.umt.tms.service.AssignmentService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assignments")
@PreAuthorize("hasRole('TRANSPORT_OFFICER')")
public class AssignmentController {
    private final AssignmentService assignments;

    public AssignmentController(AssignmentService assignments) {
        this.assignments = assignments;
    }

    record AssignRequest(List<AssignmentService.Pair> pairs) {
    }

    @GetMapping("/{tripID}")
    AssignmentService.Resources resources(@PathVariable("tripID") String tripID) {
        return assignments.resources(tripID);
    }

    @PutMapping("/{tripID}")
    void assign(@PathVariable("tripID") String tripID, @RequestBody AssignRequest request) {
        assignments.assign(tripID, request.pairs());
    }
}
