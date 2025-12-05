ifeq ($(OS),Windows_NT)
    MAVEN := mvnw.cmd
    OPEN_CMD := cmd /c start
else
    MAVEN := ./mvnw
    OPEN_CMD := open
    SETUP_CMD := chmod +x mvnw
endif

setup:
ifdef SETUP_CMD
	$(SETUP_CMD)
endif

test: setup
	$(MAVEN) clean test

coverage: setup
	$(MAVEN) clean test jacoco:report
	$(OPEN_CMD) target/site/jacoco/index.html

build: setup
	$(MAVEN) clean package

run: setup
	$(MAVEN) spring-boot:run

clean:
	$(MAVEN) clean

install: setup
	$(MAVEN) clean install