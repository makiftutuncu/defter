WEB_MODELS := :domain:jsNodeProductionLibraryDistribution
MODEL_CHECKS := :domain:jvmTest :domain:jsNodeTest :domain:testAndroidHostTest \
	:domain:bundleAndroidMainAar :domain:compileKotlinIosArm64 \
	:domain:compileKotlinIosSimulatorArm64 :domain:compileKotlinMacosArm64

.PHONY: check setup format backend web web-check

check:
	./gradlew ktlintCheck :backend:test :backend:installDist $(MODEL_CHECKS)
	test -s domain/build/outputs/aar/domain.aar
	for target in iosArm64 iosSimulatorArm64 macosArm64; do \
		test -s domain/build/classes/kotlin/$$target/main/klib/domain/default/manifest || exit 1; \
	done
	$(MAKE) web-check

setup:
	npm ci --prefix web
	cd web && ./node_modules/.bin/playwright install chromium

format:
	./gradlew ktlintFormat
	npm --prefix web run format

backend:
	./gradlew :backend:run

web:
	./gradlew :api:tapikGenerate $(WEB_MODELS)
	npm --prefix web run dev

web-check:
	./gradlew checkWebVersion :api:test $(WEB_MODELS)
	npm --prefix web run check
	npm --prefix web run build
