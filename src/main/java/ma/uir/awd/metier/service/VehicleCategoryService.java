
package ma.uir.awd.metier.service;

import java.util.List;

public interface VehicleCategoryService {

    Long createCategory(
            String name,
            String description
    );

    void updateCategory(
            Long categoryId,
            String name,
            String description
    );

    void deactivateCategory(Long categoryId);

    void reactivateCategory(Long categoryId);

    List<Long> listCategoryIds();

    boolean isCategoryActive(Long categoryId);
}
