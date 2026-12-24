package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Category;
import com.courseplatform.exception.ConflictException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.repository.CategoryRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class CategoryServiceIT extends AbstractIntegrationTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void createReadUpdateDelete() {
        Category createdCategory = categoryService.create("Программирование", "IT");
        assertThat(categoryService.requireCategory(createdCategory.getId()).getName()).isEqualTo("Программирование");

        Category updatedCategory = categoryService.update(createdCategory.getId(), "Разработка ПО", "Описание");
        assertThat(updatedCategory.getName()).isEqualTo("Разработка ПО");
        assertThat(updatedCategory.getDescription()).isEqualTo("Описание");

        categoryService.delete(createdCategory.getId());
        assertThatThrownBy(() -> categoryService.requireCategory(createdCategory.getId()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void nameIsUniqueIgnoringCase() {
        Category createdCategory = createCategory("Программирование");

        assertThatThrownBy(() -> createCategory("программирование"))
                .isInstanceOf(ConflictException.class);
        assertThat(categoryService.update(createdCategory.getId(), "Программирование", "IT").getDescription())
                .isEqualTo("IT");
    }

    @Test
    void nameHasDatabaseUniqueIndexIndependentOfServiceChecks() {
        createCategory("Программирование");

        assertThatThrownBy(() -> categoryRepository.saveAndFlush(new Category("программирование", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
