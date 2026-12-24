package com.courseplatform.support;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    private static final String CORE = "..service..";

    private static JavaClasses productionClasses;

    @BeforeAll
    static void importClasses() {
        productionClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.courseplatform");
    }

    @Test
    void coreDoesNotDependOnWebLayerOrWebDtos() {
        noClasses().that().resideInAnyPackage(CORE, "..entity..", "..repository..", "..exception..")
                .should().dependOnClassesThat().resideInAnyPackage("..web..")
                .because("веб-слой - адаптер над ядром: DTO и маппинг принадлежат адаптеру, а не сервисам")
                .check(productionClasses);
    }

    @Test
    void webLayerDoesNotAccessRepositoriesDirectly() {
        noClasses().that().resideInAPackage("..web..")
                .should().dependOnClassesThat().resideInAPackage("..repository..")
                .because("контроллеры работают через сервисы, которые владеют транзакциями и правилами")
                .check(productionClasses);
    }
}
