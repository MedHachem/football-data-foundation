import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { ApiError } from '../../../../core/models/api-error.model';
import { BingoResult } from '../../models/bingo.models';
import { makeResult } from '../../testing/bingo-fixtures';
import { BingoGameStore } from '../../state/bingo-game.store';
import { BingoResultsComponent } from './bingo-results.component';

interface FakeStore {
  sessionId: () => number | null;
  result: () => BingoResult | null;
  loading: () => boolean;
  error: () => ApiError | null;
  loadResult: jasmine.Spy;
}

function makeFakeStore(overrides: Partial<FakeStore> = {}): FakeStore {
  return {
    sessionId: () => 10,
    result: () => null,
    loading: () => false,
    error: () => null,
    loadResult: jasmine.createSpy('loadResult').and.resolveTo(undefined),
    ...overrides
  };
}

describe('BingoResultsComponent', () => {
  let fixture: ComponentFixture<BingoResultsComponent>;

  async function setup(fake: FakeStore): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [BingoResultsComponent],
      providers: [provideRouter([]), { provide: BingoGameStore, useValue: fake }]
    }).compileComponents();
    fixture = TestBed.createComponent(BingoResultsComponent);
    fixture.detectChanges();
  }

  it('shows a "no result" message and does not fetch when there is no active session', async () => {
    const fake = makeFakeStore({ sessionId: () => null });
    await setup(fake);

    expect(fake.loadResult).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('No result to show');
  });

  it('fetches the result on init when a session is active and none is loaded yet', async () => {
    const fake = makeFakeStore({ sessionId: () => 10, result: () => null });
    await setup(fake);

    expect(fake.loadResult).toHaveBeenCalled();
  });

  it('renders the final score, correct/incorrect counts and completion status for a COMPLETED session', async () => {
    const result = makeResult({ sessionStatus: 'COMPLETED', totalScore: 170, correctCount: 12, totalCells: 16 });
    await setup(makeFakeStore({ result: () => result }));

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Board Complete');
    expect(text).toContain('170');
    expect(text).toContain('pts');
    expect(text).toContain('12');
    expect(text).toContain('Correct');
    expect(text).toContain('4');
    expect(text).toContain('Incorrect');
  });

  it('shows "Time\'s Up" for an EXPIRED session rather than claiming completion', async () => {
    const result = makeResult({ sessionStatus: 'EXPIRED', correctCount: 5, totalCells: 16 });
    await setup(makeFakeStore({ result: () => result }));

    expect(fixture.nativeElement.textContent).toContain("Time's Up");
  });

  it('shows the error message when loading the result failed', async () => {
    const apiError: ApiError = { status: 500, message: 'Server exploded', fieldErrors: [], isConflict: false };
    await setup(makeFakeStore({ result: () => null, error: () => apiError }));

    expect(fixture.nativeElement.textContent).toContain('Server exploded');
  });
});
