import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Motor genérico de consultas con filtrado por Specification, ordenamiento y paginación.
 */
public final class QueryEngine {

    public record PageRequest<T>(int page, int size, Comparator<T> sortBy) {
        public PageRequest {
            if (page < 0) {
                throw new IllegalArgumentException("El número de página no puede ser negativo");
            }
            if (size <= 0) {
                throw new IllegalArgumentException("El tamaño de página debe ser mayor que cero");
            }
        }
    }

    public record PageResult<T>(
            List<T> items,
            int page,
            int size,
            long totalItems,
            int totalPages
    ) {
        public boolean hasNext() {
            return page + 1 < totalPages;
        }

        public boolean hasPrevious() {
            return page > 0 && totalPages > 0;
        }
    }

    private QueryEngine() {
    }

    public static <T> PageResult<T> query(
            List<T> source,
            Specification<T> spec,
            PageRequest<T> request
    ) {
        Objects.requireNonNull(source, "La fuente de datos no puede ser null");
        Objects.requireNonNull(spec, "La especificación no puede ser null");
        Objects.requireNonNull(request, "La petición de página no puede ser null");

        Stream<T> stream = source.stream().filter(spec::isSatisfiedBy);
        if (request.sortBy() != null) {
            stream = stream.sorted(request.sortBy());
        }
        List<T> filtered = stream.toList();

        long totalItems = filtered.size();
        int totalPages = (int) Math.ceil((double) totalItems / request.size());
        int fromIndex = request.page() * request.size();

        List<T> pageItems;
        if (fromIndex >= filtered.size()) {
            pageItems = List.of();
        } else {
            int toIndex = Math.min(fromIndex + request.size(), filtered.size());
            pageItems = filtered.subList(fromIndex, toIndex);
        }

        return new PageResult<>(pageItems, request.page(), request.size(), totalItems, totalPages);
    }
}
