package com.courseplatform.web;

import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.LessonMaterial;
import com.courseplatform.entity.Module;
import com.courseplatform.service.ContentService;
import com.courseplatform.web.dto.request.LessonCreateRequest;
import com.courseplatform.web.dto.request.LessonUpdateRequest;
import com.courseplatform.web.dto.request.MaterialRequest;
import com.courseplatform.web.dto.request.ModuleCreateRequest;
import com.courseplatform.web.dto.request.ModuleUpdateRequest;
import com.courseplatform.web.dto.response.LessonResponse;
import com.courseplatform.web.dto.response.MaterialResponse;
import com.courseplatform.web.dto.response.ModuleResponse;
import com.courseplatform.web.mapper.LessonMapper;
import com.courseplatform.web.mapper.MaterialMapper;
import com.courseplatform.web.mapper.ModuleMapper;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContentController {

    private final ContentService contentService;
    private final ModuleMapper moduleMapper;
    private final LessonMapper lessonMapper;
    private final MaterialMapper materialMapper;

    @PostMapping("/courses/{courseId}/modules")
    public ResponseEntity<ModuleResponse> addModule(@PathVariable Long courseId,
                                                    @Valid @RequestBody ModuleCreateRequest request) {
        Module createdModule = contentService.addModule(courseId, moduleMapper.toModule(request));
        return ResponseEntity.created(URI.create("/api/modules/" + createdModule.getId()))
                .body(moduleMapper.toModule(createdModule));
    }

    @GetMapping("/courses/{courseId}/modules")
    public Page<ModuleResponse> findModules(@PathVariable Long courseId,
                                            @PageableDefault(size = 20, sort = "orderIndex") Pageable pageable) {
        return contentService.findModulesOfCourse(courseId, pageable).map(moduleMapper::toModule);
    }

    @GetMapping("/modules/{id}")
    public ModuleResponse findModule(@PathVariable Long id) {
        return moduleMapper.toModule(contentService.findModule(id));
    }

    @PutMapping("/modules/{id}")
    public ModuleResponse updateModule(@PathVariable Long id, @Valid @RequestBody ModuleUpdateRequest request) {
        Module moduleChanges = new Module(request.title(), request.description(), request.orderIndex());
        return moduleMapper.toModule(contentService.updateModule(id, moduleChanges));
    }

    @DeleteMapping("/modules/{id}")
    public ResponseEntity<Void> deleteModule(@PathVariable Long id) {
        contentService.removeModule(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/modules/{moduleId}/lessons")
    public ResponseEntity<LessonResponse> addLesson(@PathVariable Long moduleId,
                                                    @Valid @RequestBody LessonCreateRequest request) {
        Lesson createdLesson = contentService.addLesson(moduleId, lessonMapper.toLesson(request));
        return ResponseEntity.created(URI.create("/api/lessons/" + createdLesson.getId()))
                .body(lessonMapper.toLesson(createdLesson));
    }

    @PutMapping("/lessons/{id}")
    public LessonResponse updateLesson(@PathVariable Long id, @Valid @RequestBody LessonUpdateRequest request) {
        Lesson lessonChanges = new Lesson(request.title(), request.orderIndex());
        lessonChanges.setContent(request.content());
        lessonChanges.setVideoUrl(request.videoUrl());
        return lessonMapper.toLesson(contentService.updateLesson(id, lessonChanges));
    }

    @DeleteMapping("/lessons/{id}")
    public ResponseEntity<Void> deleteLesson(@PathVariable Long id) {
        contentService.removeLesson(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/lessons/{lessonId}/materials")
    public ResponseEntity<MaterialResponse> addMaterial(@PathVariable Long lessonId,
                                                        @Valid @RequestBody MaterialRequest request) {
        LessonMaterial createdMaterial = contentService.addMaterial(lessonId, materialMapper.toMaterial(request));
        return ResponseEntity.created(URI.create("/api/materials/" + createdMaterial.getId()))
                .body(materialMapper.toMaterial(createdMaterial));
    }

    @PutMapping("/materials/{id}")
    public MaterialResponse updateMaterial(@PathVariable Long id, @Valid @RequestBody MaterialRequest request) {
        return materialMapper.toMaterial(contentService.updateMaterial(id, materialMapper.toMaterial(request)));
    }

    @DeleteMapping("/materials/{id}")
    public ResponseEntity<Void> deleteMaterial(@PathVariable Long id) {
        contentService.removeMaterial(id);
        return ResponseEntity.noContent().build();
    }
}
