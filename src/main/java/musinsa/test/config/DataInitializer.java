package musinsa.test.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import musinsa.test.domain.*;
import musinsa.test.domain.DayOfWeek;
import musinsa.test.repository.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.data-init.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final DepartmentRepository departmentRepository;
    private final ProfessorRepository professorRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    private final Random random = new Random(42); // 재현 가능한 시드

    // 학과 목록
    private static final String[] DEPARTMENT_NAMES = {
            "컴퓨터공학과", "소프트웨어학과", "전자공학과", "기계공학과", "화학공학과",
            "경영학과", "경제학과", "심리학과", "국어국문학과", "영어영문학과",
            "수학과", "물리학과", "생명과학과"
    };

    // 학과별 강좌 이름 토큰
    private static final Map<String, String[]> COURSE_NAMES_BY_DEPT = new LinkedHashMap<>();
    static {
        COURSE_NAMES_BY_DEPT.put("컴퓨터공학과", new String[]{
                "자료구조", "알고리즘", "운영체제", "컴퓨터네트워크", "데이터베이스",
                "컴퓨터구조", "프로그래밍언어론", "소프트웨어공학", "인공지능", "기계학습",
                "컴파일러", "분산시스템", "정보보안", "컴퓨터그래픽스", "웹프로그래밍"
        });
        COURSE_NAMES_BY_DEPT.put("소프트웨어학과", new String[]{
                "객체지향프로그래밍", "모바일앱개발", "클라우드컴퓨팅", "DevOps개론",
                "소프트웨어아키텍처", "UI/UX설계", "애자일방법론", "오픈소스SW",
                "빅데이터처리", "블록체인기초", "게임프로그래밍", "임베디드소프트웨어"
        });
        COURSE_NAMES_BY_DEPT.put("전자공학과", new String[]{
                "회로이론", "전자기학", "신호및시스템", "디지털논리회로", "반도체공학",
                "통신공학", "제어공학", "전력전자", "마이크로프로세서", "VLSI설계",
                "디지털신호처리", "광전자공학"
        });
        COURSE_NAMES_BY_DEPT.put("기계공학과", new String[]{
                "열역학", "유체역학", "고체역학", "동역학", "재료역학",
                "기계설계", "제조공학", "자동제어", "로봇공학", "CAD/CAM",
                "내연기관", "진동학"
        });
        COURSE_NAMES_BY_DEPT.put("화학공학과", new String[]{
                "화학공학개론", "반응공학", "열전달", "물질전달", "공정제어",
                "고분자공학", "생물화학공학", "촉매공학", "분리공정", "공정설계",
                "나노화학공학", "에너지공학"
        });
        COURSE_NAMES_BY_DEPT.put("경영학과", new String[]{
                "경영학원론", "마케팅원론", "재무관리", "회계원리", "조직행동론",
                "인적자원관리", "경영전략", "국제경영", "생산운영관리", "경영정보시스템",
                "소비자행동론", "브랜드관리"
        });
        COURSE_NAMES_BY_DEPT.put("경제학과", new String[]{
                "미시경제학", "거시경제학", "계량경제학", "국제경제학", "화폐금융론",
                "산업조직론", "노동경제학", "재정학", "경제수학", "게임이론",
                "행동경제학", "경제사"
        });
        COURSE_NAMES_BY_DEPT.put("심리학과", new String[]{
                "심리학개론", "발달심리학", "사회심리학", "인지심리학", "상담심리학",
                "임상심리학", "산업심리학", "성격심리학", "심리통계", "실험심리학",
                "신경심리학", "건강심리학"
        });
        COURSE_NAMES_BY_DEPT.put("국어국문학과", new String[]{
                "국어학개론", "현대문학개론", "고전문학개론", "국어음운론", "국어문법론",
                "한국현대소설", "한국현대시", "고전소설", "문학비평론", "창작실습",
                "한국어교육론", "매체언어학"
        });
        COURSE_NAMES_BY_DEPT.put("영어영문학과", new String[]{
                "영어학개론", "영문학개론", "영어음성학", "영어통사론", "영미소설",
                "영미시", "셰익스피어", "영어작문", "번역연습", "영어회화",
                "비교문학", "영미문화론"
        });
        COURSE_NAMES_BY_DEPT.put("수학과", new String[]{
                "미적분학", "선형대수학", "해석학", "대수학", "위상수학",
                "확률론", "수리통계학", "미분방정식", "이산수학", "수치해석",
                "복소해석학", "정수론"
        });
        COURSE_NAMES_BY_DEPT.put("물리학과", new String[]{
                "일반물리학", "역학", "전자기학", "양자역학", "열및통계물리",
                "광학", "현대물리학", "고체물리학", "핵물리학", "천체물리학",
                "전산물리학", "물리실험"
        });
        COURSE_NAMES_BY_DEPT.put("생명과학과", new String[]{
                "일반생물학", "세포생물학", "분자생물학", "유전학", "생화학",
                "미생물학", "생태학", "진화생물학", "면역학", "신경생물학",
                "생물정보학", "발생생물학"
        });
    }

    // 성과 이름 토큰
    private static final String[] LAST_NAMES = {
            "김", "이", "박", "최", "정", "강", "조", "윤", "장", "임",
            "한", "오", "서", "신", "권", "황", "안", "송", "류", "홍"
    };

    private static final String[] FIRST_NAMES = {
            "민준", "서윤", "예준", "서연", "도윤", "하윤", "시우", "하은", "주원", "지유",
            "지호", "지민", "현우", "수빈", "건우", "지아", "우진", "서현", "선우", "민서",
            "준서", "하린", "태윤", "윤서", "은우", "채원", "지환", "소율", "승현", "다은",
            "유준", "예린", "정우", "수아", "승우", "지원", "시현", "유나", "준혁", "채은"
    };

    // 강좌 수식어 (같은 이름 강좌를 다양하게 만들기 위해)
    private static final String[] COURSE_SUFFIXES = {
            "", " (심화)", " (기초)", " 특강", " 세미나"
    };

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        long startTime = System.currentTimeMillis();
        log.info("데이터 초기화 시작...");

        List<Department> departments = createDepartments();
        List<Professor> professors = createProfessors(departments);
        createCourses(departments, professors);
        createStudents(departments);

        long elapsed = System.currentTimeMillis() - startTime;
        log.info("데이터 초기화 완료: {}ms", elapsed);
    }

    private List<Department> createDepartments() {
        List<Department> departments = new ArrayList<>();
        for (String name : DEPARTMENT_NAMES) {
            departments.add(new Department(name));
        }
        return departmentRepository.saveAll(departments);
    }

    private List<Professor> createProfessors(List<Department> departments) {
        List<Professor> professors = new ArrayList<>();
        // 학과당 최소 8명, 총 100명 이상
        for (Department dept : departments) {
            int count = 8 + random.nextInt(5); // 8~12명
            for (int i = 0; i < count; i++) {
                String name = generateName();
                professors.add(new Professor(name, dept));
            }
        }
        return professorRepository.saveAll(professors);
    }

    private void createCourses(List<Department> departments, List<Professor> professors) {
        // 학과별 교수 맵
        Map<Long, List<Professor>> profsByDept = new LinkedHashMap<>();
        for (Professor prof : professors) {
            profsByDept.computeIfAbsent(prof.getDepartment().getId(), k -> new ArrayList<>()).add(prof);
        }

        // 교수별 사용 중인 시간 슬롯 (충돌 방지)
        Map<Long, Set<String>> professorSlots = new HashMap<>();

        List<Course> allCourses = new ArrayList<>();
        int targetTotal = 500;
        int perDept = targetTotal / departments.size(); // 약 38~39개

        for (Department dept : departments) {
            List<Professor> deptProfessors = profsByDept.get(dept.getId());
            String[] courseNames = COURSE_NAMES_BY_DEPT.getOrDefault(dept.getName(),
                    new String[]{"전공기초", "전공심화", "전공실습", "전공세미나", "전공특강"});

            int created = 0;
            int nameIndex = 0;

            while (created < perDept) {
                String baseName = courseNames[nameIndex % courseNames.length];
                String suffix = COURSE_SUFFIXES[(nameIndex / courseNames.length) % COURSE_SUFFIXES.length];
                String courseName = baseName + suffix;
                nameIndex++;

                int credits = pickCredits();
                int capacity = 20 + random.nextInt(31); // 20~50

                // 라운드 로빈으로 교수 배정
                Professor professor = deptProfessors.get(created % deptProfessors.size());

                Course course = new Course(courseName, credits, capacity, dept, professor);

                // 시간 슬롯 배정
                boolean assigned = assignSchedule(course, professor, professorSlots, credits);
                if (!assigned) {
                    // 슬롯이 부족하면 다른 교수에게 시도
                    boolean found = false;
                    for (Professor altProf : deptProfessors) {
                        course = new Course(courseName, credits, capacity, dept, altProf);
                        if (assignSchedule(course, altProf, professorSlots, credits)) {
                            found = true;
                            break;
                        }
                    }
                    if (!found) continue; // 슬롯 할당 불가 시 스킵
                }

                allCourses.add(course);
                created++;
            }
        }

        // 500개 미달이면 추가 생성
        while (allCourses.size() < 500) {
            Department dept = departments.get(random.nextInt(departments.size()));
            List<Professor> deptProfessors = profsByDept.get(dept.getId());
            String[] courseNames = COURSE_NAMES_BY_DEPT.getOrDefault(dept.getName(),
                    new String[]{"특별주제연구"});

            String baseName = courseNames[random.nextInt(courseNames.length)];
            String courseName = baseName + " " + (char) ('A' + random.nextInt(26));
            int credits = pickCredits();
            int capacity = 20 + random.nextInt(31);

            for (Professor prof : deptProfessors) {
                Course course = new Course(courseName, credits, capacity, dept, prof);
                if (assignSchedule(course, prof, professorSlots, credits)) {
                    allCourses.add(course);
                    break;
                }
            }
        }

        courseRepository.saveAll(allCourses);
        log.info("강좌 {}개 생성 완료", allCourses.size());
    }

    private boolean assignSchedule(Course course, Professor professor,
                                   Map<Long, Set<String>> professorSlots, int credits) {
        Set<String> usedSlots = professorSlots.computeIfAbsent(professor.getId(), k -> new HashSet<>());
        DayOfWeek[] days = DayOfWeek.values();

        if (credits <= 2) {
            // 1~2학점: 하루에 연속 교시
            return assignSingleDayBlock(course, usedSlots, days, credits);
        } else if (credits == 3) {
            // 3학점: 하루 3교시 연속 또는 2일 분산 (1.5h + 1.5h → 2+1)
            if (random.nextBoolean()) {
                return assignSingleDayBlock(course, usedSlots, days, 3);
            } else {
                return assignTwoDayBlock(course, usedSlots, days, 2, 1);
            }
        } else {
            // 4학점: 2일 × 2교시
            return assignTwoDayBlock(course, usedSlots, days, 2, 2);
        }
    }

    private boolean assignSingleDayBlock(Course course, Set<String> usedSlots,
                                         DayOfWeek[] days, int periods) {
        List<DayOfWeek> shuffledDays = new ArrayList<>(List.of(days));
        Collections.shuffle(shuffledDays, random);

        for (DayOfWeek day : shuffledDays) {
            for (int startPeriod = 1; startPeriod <= 10 - periods; startPeriod++) {
                boolean available = true;
                for (int p = 0; p < periods; p++) {
                    if (usedSlots.contains(day + "_" + (startPeriod + p))) {
                        available = false;
                        break;
                    }
                }
                if (available) {
                    for (int p = 0; p < periods; p++) {
                        int period = startPeriod + p;
                        course.addSchedule(day, period);
                        usedSlots.add(day + "_" + period);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private boolean assignTwoDayBlock(Course course, Set<String> usedSlots,
                                      DayOfWeek[] days, int periodsDay1, int periodsDay2) {
        List<DayOfWeek> shuffledDays = new ArrayList<>(List.of(days));
        Collections.shuffle(shuffledDays, random);

        for (int i = 0; i < shuffledDays.size(); i++) {
            for (int j = i + 1; j < shuffledDays.size(); j++) {
                DayOfWeek day1 = shuffledDays.get(i);
                DayOfWeek day2 = shuffledDays.get(j);

                for (int sp1 = 1; sp1 <= 10 - periodsDay1; sp1++) {
                    boolean available1 = true;
                    for (int p = 0; p < periodsDay1; p++) {
                        if (usedSlots.contains(day1 + "_" + (sp1 + p))) {
                            available1 = false;
                            break;
                        }
                    }
                    if (!available1) continue;

                    for (int sp2 = 1; sp2 <= 10 - periodsDay2; sp2++) {
                        boolean available2 = true;
                        for (int p = 0; p < periodsDay2; p++) {
                            if (usedSlots.contains(day2 + "_" + (sp2 + p))) {
                                available2 = false;
                                break;
                            }
                        }
                        if (available2) {
                            for (int p = 0; p < periodsDay1; p++) {
                                course.addSchedule(day1, sp1 + p);
                                usedSlots.add(day1 + "_" + (sp1 + p));
                            }
                            for (int p = 0; p < periodsDay2; p++) {
                                course.addSchedule(day2, sp2 + p);
                                usedSlots.add(day2 + "_" + (sp2 + p));
                            }
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private void createStudents(List<Department> departments) {
        List<Student> students = new ArrayList<>();
        int targetCount = 10000;
        int perDept = targetCount / departments.size();

        for (Department dept : departments) {
            for (int i = 0; i < perDept; i++) {
                String name = generateName();
                // 학번: 2021 ~ 2025 + 학과인덱스(2자리) + 순번(4자리)
                int year = 2021 + random.nextInt(5);
                String deptCode = String.format("%02d", dept.getId());
                String seq = String.format("%04d", i + 1);
                String studentNumber = year + deptCode + seq;

                students.add(new Student(name, studentNumber, dept));
            }
        }

        // 10,000명 미달 시 보충
        while (students.size() < 10000) {
            Department dept = departments.get(random.nextInt(departments.size()));
            String name = generateName();
            String studentNumber = "2025" + String.format("%02d", dept.getId()) + String.format("%04d", students.size());
            students.add(new Student(name, studentNumber, dept));
        }

        studentRepository.saveAll(students);
        log.info("학생 {}명 생성 완료", students.size());
    }

    private String generateName() {
        String lastName = LAST_NAMES[random.nextInt(LAST_NAMES.length)];
        String firstName = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
        return lastName + firstName;
    }

    private int pickCredits() {
        int r = random.nextInt(100);
        if (r < 10) return 1;
        if (r < 40) return 2;
        if (r < 90) return 3;
        return 4;
    }
}
