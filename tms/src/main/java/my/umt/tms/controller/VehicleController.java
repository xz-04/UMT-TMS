package my.umt.tms.controller;

import java.util.List;
import my.umt.tms.service.VehicleService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vehicles")
@PreAuthorize("hasRole('TRANSPORT_OFFICER')")
public class VehicleController {
    private final VehicleService vehicles;

    public VehicleController(VehicleService vehicles) {
        this.vehicles = vehicles;
    }

    @GetMapping
    List<VehicleService.VehicleView> list() {
        return vehicles.list();
    }

    @PostMapping
    void add(@RequestBody VehicleService.VehicleInput input) {
        vehicles.add(input);
    }

    @PutMapping("/{plateNo}")
    void update(@PathVariable("plateNo") String plateNo, @RequestBody VehicleService.VehicleInput input) {
        vehicles.update(plateNo, input);
    }

    @DeleteMapping("/{plateNo}")
    void delete(@PathVariable("plateNo") String plateNo) {
        vehicles.delete(plateNo);
    }
}
