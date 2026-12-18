package campussurvival.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Runs the campus maze, course attempts, and graduation rules. */
public class Game {
        /** Credit score required in addition to passing every core course. */
        public static final int GRADUATION_CREDITS = 120;
        private static final int EVENT_TICKS = 4;
        private static final List<String> NAMES = List.of("Prof. Smith", "Prof. Jones", "Prof. Lee", "Prof. Brown",
                        "Prof. Patel", "Prof. Nguyen", "Prof. Garcia", "Prof. Kim", "Prof. Wilson", "Prof. Chen",
                        "Prof. Singh", "Prof. Taylor");

        private final Random random = new Random();
        /** Remembers the next question for each course when a new run starts. */
        private final Map<String, Integer> nextQuestionByCourse = new HashMap<>();
        private Difficulty difficulty = Difficulty.NORMAL;
        private GameMap gameMap;
        private Long mapSeed;
        private Student student;
        private List<Course> courses = List.of();
        private List<Professor> professors;
        private List<Reward> rewards;
        private List<BonusReward> bonusRewards;
        private List<Penalty> penalties;
        private GameStatus status;
        private Course activeCourse;
        private Question activeQuestion;
        private Position lastAttempt;
        private int tickCount;
        private int nextBonusTick;
        private int professorGraceUntil;
        private int totalInitialRewards;
        private String loseReason;
        private String lastEvent = "";
        private int eventAmount;
        private int eventTick;
        private boolean eventGood;

        /** Creates and starts a fresh Normal-difficulty run. */
        public Game() {
                this(true);
        }

        /**
         * Allows the menu to open before map validation; Play reports startup errors.
         * 
         * @param startNow whether to construct the initial run immediately
         */
        public Game(boolean startNow) {
                status = GameStatus.MENU;
                if (startNow)
                        start();
        }

        /** Starts an independent run with fresh course results, credits, and timers. */
        public void start() {
                GameMap map = new GameMap(mapSeed == null ? CampusGenerator.nextSeed(getCurrentMapSeed()) : mapSeed);
                List<Course> newCourses = List.copyOf(CourseCatalog.create(map.getRewardSpawns()));
                validateCourses(map, newCourses);
                gameMap = map;
                courses = newCourses;
                student = new Student(map.getEntrancePosition());
                professors = new ArrayList<>();
                List<String> names = new ArrayList<>(NAMES);
                Collections.shuffle(names, random);
                List<Position> starts = map.getProfessorSpawns();
                for (int i = 0; i < starts.size(); i++) {
                        professors.add(new Professor(starts.get(i), names.get(i % names.size())));
                }
                rewards = new ArrayList<>();
                for (Position position : map.getRewardSpawns()) {
                        if (getCourseAt(position) == null) {
                                rewards.add(new RegularReward(position, 3 + random.nextInt(2)));
                        }
                }
                totalInitialRewards = rewards.size();
                bonusRewards = new ArrayList<>();
                penalties = new ArrayList<>();
                for (Position position : map.getFailedExamSpawns()) {
                        penalties.add(new Penalty(position, PenaltyType.FAILED_EXAM));
                }
                for (Position position : map.getMissedDeadlineSpawns()) {
                        penalties.add(new Penalty(position, PenaltyType.MISSED_DEADLINE));
                }
                status = GameStatus.PLAYING;
                activeCourse = null;
                activeQuestion = null;
                lastAttempt = null;
                tickCount = 0;
                professorGraceUntil = 0;
                nextBonusTick = 8;
                loseReason = "";
                setEvent("Collect credits. Press E on a course tile to answer one question.", 0, true);
        }

        /**
         * Fixes the seed used to build the campus of every following run, so a run can be
         * reproduced for tests, screenshots and bug reports. Null returns to a new random
         * campus on each Play and Retry.
         *
         * @param mapSeed seed for the next campuses, or null
         */
        public void setMapSeed(Long mapSeed) {
                this.mapSeed = mapSeed;
        }

        /**
         * Returns the seed that built the current campus.
         *
         * @return the seed, or null before the first run starts
         */
        public Long getCurrentMapSeed() {
                return gameMap == null ? null : gameMap.getSeed();
        }

        /**
         * Starts a fresh run using the requested professor pacing.
         *
         * @param difficulty selected difficulty; null uses Normal
         */
        public void start(Difficulty difficulty) {
                this.difficulty = difficulty == null ? Difficulty.NORMAL : difficulty;
                start();
        }

        private void validateCourses(GameMap map, List<Course> definitions) {
                Set<String> codes = new HashSet<>();
                Set<Position> positions = new HashSet<>();
                int credits = (map.getRewardSpawns().size() - definitions.size()) * 3;
                for (Course course : definitions) {
                        if (!codes.add(course.getCode()) || !positions.add(course.getPosition())
                                        || !map.getRewardSpawns().contains(course.getPosition())
                                        || !map.isWalkable(course.getPosition())) {
                                throw new IllegalStateException("Invalid or overlapping course: " + course.getCode());
                        }
                        credits += course.getCredits();
                }
                credits += map.getFailedExamSpawns().size() * PenaltyType.FAILED_EXAM.getDeduction()
                                + map.getMissedDeadlineSpawns().size() * PenaltyType.MISSED_DEADLINE.getDeduction();
                if (definitions.isEmpty() || credits < GRADUATION_CREDITS) {
                        throw new IllegalStateException(
                                        "The campus must offer enough credit score even after all map penalties.");
                }
                Set<String> resolved = new HashSet<>(CourseCatalog.COMPLETED_AT_START);
                while (!resolved.containsAll(codes)) {
                        int before = resolved.size();
                        for (Course course : definitions) {
                                if (resolved.containsAll(course.getPrerequisites())) {
                                        resolved.add(course.getCode());
                                }
                        }
                        if (resolved.size() == before) {
                                throw new IllegalStateException(
                                                "Course prerequisites contain a cycle or unknown course.");
                        }
                }
        }

        /**
         * Moves one cell without automatically opening course questions.
         * 
         * @param direction requested step; null or NONE does not move
         * @return whether the student entered another cell
         */
        public boolean moveStudent(Direction direction) {
                if (status != GameStatus.PLAYING || direction == null || direction == Direction.NONE) {
                        return false;
                }
                Position next = student.getPosition().translate(direction.getDRow(), direction.getDCol());
                if (!gameMap.isWalkable(next)) {
                        return false;
                }
                student.setPosition(next);
                if (!next.equals(lastAttempt)) {
                        lastAttempt = null;
                }
                if (checkCaught()) {
                        return true;
                }
                collectItems();
                if (checkLoseCondition())
                        return true;
                refreshExit();
                if (checkWinCondition()) {
                        status = GameStatus.WIN;
                }
                return true;
        }

        /**
         * Advances the world by 500 ms. Course panels freeze the clock and all moving
         * items.
         */
        public void advanceWorld() {
                if (status != GameStatus.PLAYING) {
                        return;
                }
                if (checkLoseCondition())
                        return;
                tickCount++;
                if (tickCount > professorGraceUntil && difficulty.shouldProfessorsMove(tickCount)) {
                        for (Professor professor : professors) {
                                professor.chase(student, gameMap, professors);
                                if (checkCaught()) {
                                        return;
                                }
                        }
                }
                updateBonuses();
                refreshExit();
        }

        private boolean checkCaught() {
                for (Professor professor : professors) {
                        if (professor.getPosition().equals(student.getPosition())) {
                                status = GameStatus.LOSE;
                                loseReason = "Caught by " + professor.getName() + "!";
                                return true;
                        }
                }
                return false;
        }

        private void collectItems() {
                Position position = student.getPosition();
                for (int i = 0; i < rewards.size(); i++) {
                        Reward reward = rewards.get(i);
                        if (position.equals(reward.getPosition())) {
                                reward.apply(student);
                                rewards.remove(i);
                                setEvent("Credit pickup: +" + reward.getAmount() + " credits", reward.getAmount(),
                                                true);
                                break;
                        }
                }
                for (int i = 0; i < bonusRewards.size(); i++) {
                        BonusReward bonus = bonusRewards.get(i);
                        if (position.equals(bonus.getPosition())) {
                                bonusRewards.remove(i);
                                if (!bonus.isExpired()) {
                                        bonus.apply(student);
                                        setEvent(bonus.getType().getDisplayName() + " bonus: +" + bonus.getAmount()
                                                        + " credits",
                                                        bonus.getAmount(), true);
                                }
                                break;
                        }
                }
                for (int i = 0; i < penalties.size(); i++) {
                        Penalty penalty = penalties.get(i);
                        if (position.equals(penalty.getPosition())) {
                                penalty.apply(student);
                                penalties.remove(i);
                                setEvent(penalty.getType().getDescription() + ": " + penalty.getAmount()
                                                + " credit score",
                                                penalty.getAmount(), false);
                                break;
                        }
                }
        }

        private void updateBonuses() {
                for (int i = bonusRewards.size() - 1; i >= 0; i--) {
                        BonusReward bonus = bonusRewards.get(i);
                        bonus.tick();
                        if (bonus.isExpired()) {
                                bonusRewards.remove(i);
                        }
                }
                if (bonusRewards.isEmpty() && tickCount >= nextBonusTick) {
                        List<Position> free = new ArrayList<>();
                        for (int row = 1; row < gameMap.getRows() - 1; row++) {
                                for (int col = 1; col < gameMap.getCols() - 1; col++) {
                                        Position position = new Position(row, col);
                                        if (gameMap.isWalkable(position) && isFree(position)) {
                                                free.add(position);
                                        }
                                }
                        }
                        if (!free.isEmpty()) {
                                BonusType[] types = BonusType.values();
                                bonusRewards.add(new BonusReward(free.get(random.nextInt(free.size())),
                                                types[random.nextInt(types.length)], 8));
                        }
                        nextBonusTick = tickCount + 16 + random.nextInt(9);
                }
        }

        private boolean isFree(Position position) {
                if (position.equals(student.getPosition()) || getCourseAt(position) != null) {
                        return false;
                }
                for (Professor professor : professors) {
                        if (position.equals(professor.getPosition())) {
                                return false;
                        }
                }
                for (Reward reward : rewards) {
                        if (position.equals(reward.getPosition())) {
                                return false;
                        }
                }
                for (Penalty penalty : penalties) {
                        if (position.equals(penalty.getPosition()))
                                return false;
                }
                return true;
        }

        /**
         * Explains why a course cannot be attempted.
         * 
         * @param course course to check
         * @return a lock reason, or an empty string when the course is available
         */
        public String getCourseLockReason(Course course) {
                if (courses == null || course == null || !courses.contains(course)) {
                        return "This course is not part of the current run.";
                }
                List<String> missing = missingPrerequisites(course);
                if (!missing.isEmpty()) {
                        return "Pass " + String.join(", ", missing) + " first.";
                }
                if (course.isPassed()) {
                        return "Course already passed.";
                }
                if (course.getPosition().equals(lastAttempt)) {
                        return "Leave this tile and return before another attempt.";
                }
                return "";
        }

        /** @return whether a course in the current run has an unmet prerequisite */
        public boolean isPrerequisiteLocked(Course course) {
                return courses != null && course != null && courses.contains(course)
                                && !missingPrerequisites(course).isEmpty();
        }

        private List<String> missingPrerequisites(Course course) {
                List<String> missing = new ArrayList<>();
                for (String code : course.getPrerequisites()) {
                        boolean passed = CourseCatalog.COMPLETED_AT_START.contains(code);

                        for (Course prerequisite : courses) {
                                if (prerequisite.getCode().equals(code)) {
                                        passed = prerequisite.isPassed();
                                        break;
                                }
                        }
                        if (!passed) {
                                missing.add(code);
                        }
                }
                return missing;
        }

        /**
         * Checks prerequisites, pass state, and retry eligibility during gameplay.
         * 
         * @param course course to check
         * @return whether the course is currently available for an attempt
         */
        public boolean canAttempt(Course course) {
                return status == GameStatus.PLAYING && getCourseLockReason(course).isEmpty();
        }

        /** Leaves the run inactive; selecting Play constructs fresh session results. */
        public void quitToMenu() {
                activeCourse = null;
                activeQuestion = null;
                status = GameStatus.MENU;
        }

        /**
         * Opens the course under the student when its requirements are met.
         * 
         * @return the active course, or null when no eligible course is underfoot
         */
        public Course beginCourse() {
                if (status != GameStatus.PLAYING)
                        return null;
                Course course = getCourseAt(student.getPosition());
                if (!canAttempt(course)) {
                        String reason = course == null ? "Stand on a numbered course tile and press E."
                                        : getCourseLockReason(course);
                        setEvent(reason, 0, false);
                        return null;
                }
                activeCourse = course;
                int index = nextQuestionByCourse.getOrDefault(course.getCode(), 0);
                activeQuestion = course.getQuestions().get(index);
                status = GameStatus.STUDYING;
                return course;
        }

        /**
         * Accepts one valid choice and awards credits on the first correct answer.
         * 
         * @param optionIndex zero-based displayed answer index
         * @return whether a valid submission was recorded, including a failed answer
         */
        public boolean answerCourse(int optionIndex) {
                if (status != GameStatus.STUDYING || activeCourse == null || activeQuestion == null
                                || !courses.contains(activeCourse) || optionIndex < 0
                                || optionIndex >= activeQuestion.getOptions().size()
                                || !activeCourse.getPosition().equals(student.getPosition())) {
                        return false;
                }
                boolean correct = activeQuestion.isCorrect(optionIndex);
                activeCourse.recordResult(correct);
                String code = activeCourse.getCode();
                int index = nextQuestionByCourse.getOrDefault(code, 0);
                nextQuestionByCourse.put(code, (index + 1) % activeCourse.getQuestions().size());
                if (correct) {
                        int earned = activeCourse.awardCredits() ? activeCourse.getCredits() : 0;
                        student.addCredits(earned);
                        List<String> unlocked = new ArrayList<>();
                        for (Course course : courses) {
                                if (!course.isPassed() && course.getPrerequisites().contains(activeCourse.getCode())
                                                && getCourseLockReason(course).isEmpty()) {
                                        unlocked.add(course.getCode());
                                }
                        }
                        String message = activeCourse.getCode() + ": Passed | +" + earned + " credits";
                        if (!unlocked.isEmpty()) {
                                message += " | Unlocked: " + String.join(", ", unlocked);
                        }
                        setEvent(message, earned, true);
                } else {
                        setEvent(activeCourse.getCode() + ": Failed. Leave and return to retry.", 0, false);
                }
                lastAttempt = activeCourse.getPosition();
                activeCourse = null;
                activeQuestion = null;
                status = GameStatus.PLAYING;
                // Give the student two active world ticks before professors chase again.
                professorGraceUntil = tickCount + 2;
                refreshExit();
                return true;
        }

        /** Cancelling records no attempt and grants no new professor grace. */
        public void cancelCourse() {
                if (status == GameStatus.STUDYING) {
                        activeCourse = null;
                        activeQuestion = null;
                        status = GameStatus.PLAYING;
                        setEvent("Attempt cancelled.", 0, true);
                }
        }

        /** @return whether a negative credit score has just ended the active run */
        public boolean checkLoseCondition() {
                if (status == GameStatus.PLAYING && student != null && student.getCredits() < 0) {
                        status = GameStatus.LOSE;
                        loseReason = "Credit score dropped below zero.";
                        return true;
                }
                return false;
        }

        /** @return the number of courses passed during this run */
        public int getPassedCourseCount() {
                int passed = 0;
                for (Course course : courses) {
                        if (course.isPassed()) {
                                passed++;
                        }
                }
                return passed;
        }

        /** @return whether the credit threshold and all course requirements are met */
        public boolean canGraduate() {
                return student != null && !courses.isEmpty() && student.getCredits() >= GRADUATION_CREDITS
                                && getPassedCourseCount() == courses.size();
        }

        /** @return the remaining graduation requirements or the open-exit message */
        public String getGraduationMessage() {
                if (student == null)
                        return "Start a game to begin.";
                if (canGraduate()) {
                        return "Exit open - reach Graduation Hall";
                }
                List<String> needed = new ArrayList<>();
                if (student.getCredits() < GRADUATION_CREDITS) {
                        int credits = GRADUATION_CREDITS - student.getCredits();
                        needed.add(credits + (credits == 1 ? " credit" : " credits"));
                }
                int remaining = courses.size() - getPassedCourseCount();
                if (remaining > 0) {
                        needed.add(remaining + (remaining == 1 ? " core course" : " core courses"));
                }
                return "Exit locked: " + String.join(" | ", needed);
        }

        private void refreshExit() {
                gameMap.setExitUnlocked(canGraduate());
        }

        /** @return whether an eligible student has entered the unlocked exit */
        public boolean checkWinCondition() {
                return canGraduate() && gameMap.isExitUnlocked()
                                && student.getPosition().equals(gameMap.getExitPosition());
        }

        /**
         * Finds a station at the supplied map coordinate.
         * 
         * @param position position to check
         * @return the course at that position, or null when there is none
         */
        public Course getCourseAt(Position position) {
                for (Course course : courses) {
                        if (course.getPosition().equals(position)) {
                                return course;
                        }
                }
                return null;
        }

        /** @return the course underfoot or adjacent, preferring an unfinished course */
        public Course getNearbyCourse() {
                if (student == null)
                        return null;
                Position position = student.getPosition();
                Course current = getCourseAt(position);
                if (current != null)
                        return current;
                Course nearby = null;
                for (Course course : courses) {
                        Position target = course.getPosition();
                        int distance = Math.abs(position.getRow() - target.getRow())
                                        + Math.abs(position.getCol() - target.getCol());
                        if (distance == 1) {
                                if (!course.isPassed())
                                        return course;
                                nearby = course;
                        }
                }
                return nearby;
        }

        private void setEvent(String message, int amount, boolean good) {
                lastEvent = message;
                eventAmount = amount;
                eventTick = tickCount;
                eventGood = good;
        }

        /** @return pickup or course feedback while its display lifetime remains */
        public String getRecentEvent() {
                return tickCount - eventTick < EVENT_TICKS ? lastEvent : "";
        }

        /** @return the recent credit change, or zero when the feedback has expired */
        public int getRecentEventAmount() {
                return getRecentEvent().isEmpty() ? 0 : eventAmount;
        }

        /** @return whether recent feedback describes a positive result */
        public boolean isRecentEventGood() {
                return eventGood;
        }

        /** @return the active campus map, or null before the first run */
        public GameMap getGameMap() {
                return gameMap;
        }

        /** @return the student, or null before the first run */
        public Student getStudent() {
                return student;
        }

        /** @return the immutable list of this run's course results */
        public List<Course> getCourses() {
                return courses;
        }

        /** @return the course being attempted, or null outside a question */
        public Course getActiveCourse() {
                return activeCourse;
        }

        /** @return the current question, or null outside an attempt */
        public Question getActiveQuestion() {
                return activeQuestion;
        }

        /** @return the active professor list */
        public List<Professor> getProfessors() {
                return professors;
        }

        /** @return the regular credit pickups still on the map */
        public List<Reward> getRewards() {
                return rewards;
        }

        /** @return the current temporary bonuses */
        public List<BonusReward> getBonusRewards() {
                return bonusRewards;
        }

        /** @return the penalties still on the map */
        public List<Penalty> getPenalties() {
                return penalties;
        }

        /** @return the current run or menu state */
        public GameStatus getStatus() {
                return status;
        }

        /** @return the selected professor difficulty */
        public Difficulty getDifficulty() {
                return difficulty;
        }

        /** @return the number of elapsed active world ticks */
        public int getTickCount() {
                return tickCount;
        }

        /** @return the number of whole seconds spent in active play */
        public int getElapsedSeconds() {
                return tickCount / 2;
        }

        /** @return the number of regular pickups present when the run started */
        public int getTotalInitialRewards() {
                return totalInitialRewards;
        }

        /** @return the loss explanation, or an empty string before a loss */
        public String getLoseReason() {
                return loseReason;
        }

        /** @return active elapsed time formatted as minutes and seconds */
        public String getFormattedElapsedTime() {
                int seconds = getElapsedSeconds();
                return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
        }
}
