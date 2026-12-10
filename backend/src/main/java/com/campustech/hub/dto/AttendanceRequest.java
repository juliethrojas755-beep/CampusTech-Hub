import jakarta.validation.constraints.NotNull;
public record AttendanceRequest( @NotNull(message = "El estado de asistencia es obligatorio") Boolean attended ) {


}