import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';

import { GameTimerComponent } from './game-timer.component';

describe('GameTimerComponent', () => {
  let fixture: ComponentFixture<GameTimerComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [GameTimerComponent] }).compileComponents();
    fixture = TestBed.createComponent(GameTimerComponent);
  });

  it('shows remaining time for a deadline in the future', fakeAsync(() => {
    const expiresAt = new Date(Date.now() + 2 * 60 * 60 * 1000).toISOString();
    fixture.componentRef.setInput('expiresAt', expiresAt);
    fixture.componentRef.setInput('challengeDate', new Date().toISOString().slice(0, 10));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('h');
    expect(fixture.nativeElement.textContent).toContain('left');

    tick(1000);
    fixture.destroy();
  }));

  it('emits "expired" exactly once, and only after the countdown actually reaches zero - never before', fakeAsync(() => {
    const expiresAt = new Date(Date.now() + 1500).toISOString();
    fixture.componentRef.setInput('expiresAt', expiresAt);
    fixture.componentRef.setInput('challengeDate', new Date().toISOString().slice(0, 10));
    const expiredEvents: void[] = [];
    fixture.componentInstance.expired.subscribe(() => expiredEvents.push(undefined));
    fixture.detectChanges();

    tick(1000);
    expect(expiredEvents.length).toBe(0);

    tick(1000);
    expect(expiredEvents.length).toBe(1);

    tick(2000);
    expect(expiredEvents.length).toBe(1);

    fixture.destroy();
  }));

  it('shows "Time\'s up" once already past the deadline', () => {
    const expiresAt = new Date(Date.now() - 5000).toISOString();
    fixture.componentRef.setInput('expiresAt', expiresAt);
    fixture.componentRef.setInput('challengeDate', new Date().toISOString().slice(0, 10));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain("Time's up");
    fixture.destroy();
  });
});
