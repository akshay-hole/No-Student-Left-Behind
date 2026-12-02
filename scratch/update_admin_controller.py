path = 'backend/src/main/java/com/no_student_left_behind/backend/controller/AdminController.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

target = "    private final com.no_student_left_behind.backend.service.DataInitializerService dataInitializerService;"
replacement = """    private final com.no_student_left_behind.backend.service.DataInitializerService dataInitializerService;
    private final com.no_student_left_behind.backend.service.DemoDataSeederService demoDataSeederService;

    @GetMapping("/demo-seeder/preview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemoSeedResultDto> previewDemoSeed() {
        return ResponseEntity.ok(demoDataSeederService.previewDemoSeed());
    }

    @PostMapping("/demo-seeder/execute")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemoSeedResultDto> executeDemoSeed(
            @RequestParam(defaultValue = "false") boolean dryRun
    ) {
        return ResponseEntity.ok(demoDataSeederService.executeDemoSeed(dryRun));
    }

    @GetMapping("/demo-seeder/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemoSeedResultDto> verifyDemoSeed() {
        return ResponseEntity.ok(demoDataSeederService.verifyDemoSeedData());
    }"""

content = content.replace(target, replacement)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Updated AdminController.java successfully!")

