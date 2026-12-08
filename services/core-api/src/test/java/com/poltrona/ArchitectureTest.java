package com.poltrona;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

// Dependency rules from docs/05-architecture.md.
@AnalyzeClasses(packages = "com.poltrona", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainDependsOnlyOnDomainAndJava = classes()
            .that().resideInAPackage("..domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("..domain..", "java..");

    @ArchTest
    static final ArchRule applicationDependsOnlyOnApplicationDomainAndJava = classes()
            .that().resideInAPackage("..application..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("..application..", "..domain..", "java..");

    @ArchTest
    static final ArchRule adaptersDoNotDependOnEachOther = slices()
            .matching("com.poltrona.(*).adapter.(*).(*)..")
            .should().notDependOnEachOther();

    @ArchTest
    static final ArchRule onlyStripeAdapterUsesStripeSdk = noClasses()
            .that().resideOutsideOfPackage("com.poltrona.payment.adapter.out.gateway.stripe..")
            .should().dependOnClassesThat().resideInAPackage("com.stripe..");
}
