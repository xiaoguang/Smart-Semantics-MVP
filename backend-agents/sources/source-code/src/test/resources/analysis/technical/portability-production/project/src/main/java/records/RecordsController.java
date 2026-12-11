package records;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/records")
public final class RecordsController {
  private final RecordService service;

  public RecordsController(RecordService service) {
    this.service = service;
  }

  @GetMapping("/list")
  public int list(@RequestParam("code") String code) {
    return service.count(code);
  }
}
