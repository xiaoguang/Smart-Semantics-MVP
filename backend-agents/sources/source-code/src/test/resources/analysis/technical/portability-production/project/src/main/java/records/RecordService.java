package records;

public final class RecordService {
  private final RecordMapper mapper;

  public RecordService(RecordMapper mapper) {
    this.mapper = mapper;
  }

  public int count(String code) {
    return mapper.count(code);
  }
}
