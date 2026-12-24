package com.courseplatform.service;

import com.courseplatform.entity.Category;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.CategoryRepository;
import com.courseplatform.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;

    @Transactional
    public Category create(String name, String description) {
        String trimmedName = name.trim();
        if (categoryRepository.existsByNameIgnoreCase(trimmedName)) {
            throw BusinessException.conflict("Категория \"%s\" уже существует".formatted(trimmedName));
        }
        Category category = new Category(trimmedName, description);
        return categoryRepository.saveAndFlush(category);
    }

    @Transactional
    public Category update(Long id, String name, String description) {
        String trimmedName = name.trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw BusinessException.conflict("Категория \"%s\" уже существует".formatted(trimmedName));
        }
        Category category = requireCategory(id);
        category.setName(trimmedName);
        category.setDescription(description);
        return category;
    }

    @Transactional
    public void delete(Long id) {
        Category category = requireCategory(id);
        if (courseRepository.existsByCategoryId(id)) {
            throw BusinessException.rule(
                    "Нельзя удалить категорию \"%s\": к ней привязаны курсы".formatted(category.getName()));
        }
        categoryRepository.delete(category);
        categoryRepository.flush();
    }

    public Category requireCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Категория", id));
    }
}
