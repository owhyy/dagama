package uvt.sp.dagama.common;

/** Raised when an API request refers to an entity that does not exist. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String resource, long id) {
        super(resource + " " + id + " not found");
    }
}
