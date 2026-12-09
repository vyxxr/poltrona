package com.poltrona;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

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
    static final ArchRule modulesUseOnlyEachOthersPublicApi = classes()
            .should(new OnlyUseOtherModulesThroughPublicApi());

    @ArchTest
    static final ArchRule onlyStripeAdapterUsesStripeSdk = noClasses()
            .that().resideOutsideOfPackage("com.poltrona.payment.adapter.out.gateway.stripe..")
            .should().dependOnClassesThat().resideInAPackage("com.stripe..");

    /**
     * A module may use another module's inbound ports and domain events only.
     * {@code shared} is open to every module.
     */
    private static class OnlyUseOtherModulesThroughPublicApi extends ArchCondition<JavaClass> {

        private static final String ROOT = "com.poltrona.";

        OnlyUseOtherModulesThroughPublicApi() {
            super("only use other modules through their inbound ports and domain events");
        }

        @Override
        public void check(JavaClass origin, ConditionEvents events) {
            for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                JavaClass target = dependency.getTargetClass();
                if (entersAnotherModule(origin, target) && !isPublicApi(target)) {
                    events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                }
            }
        }

        private static boolean entersAnotherModule(JavaClass origin, JavaClass target) {
            String targetModule = moduleOf(target);
            return !targetModule.isEmpty()
                    && !targetModule.equals("shared")
                    && !targetModule.equals(moduleOf(origin));
        }

        private static boolean isPublicApi(JavaClass target) {
            String modulePackage = ROOT + moduleOf(target);
            String targetPackage = target.getPackageName();
            return targetPackage.startsWith(modulePackage + ".application.port.in")
                    || targetPackage.startsWith(modulePackage + ".domain.event");
        }

        private static String moduleOf(JavaClass javaClass) {
            String packageName = javaClass.getPackageName();
            if (!packageName.startsWith(ROOT)) {
                return "";
            }
            return packageName.substring(ROOT.length()).split("\\.")[0];
        }
    }
}
