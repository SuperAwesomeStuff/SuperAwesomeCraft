package com.superawesomestuff.craft.fastgametest;

/**
 * Tests run up to 50 at a time, so the time between a test's start and end is mostly other tests' work. Instead, each test is
 * charged for its own code, plus an equal share of the rest of every tick it's there for. So the times can be added up per class.
 */
public interface TestTimer {
	void charge(long nanos);
}
