import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { IntelligentAssistant } from './intelligent-assistant';

describe('IntelligentAssistant', () => {
  let component: IntelligentAssistant;
  let fixture: ComponentFixture<IntelligentAssistant>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [IntelligentAssistant],
      providers: [provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(IntelligentAssistant);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('shows prompts for the selected assistant and fills the composer', () => {
    component.selectBot(component.bots[1]);

    expect(component.visiblePrompts.every(prompt => prompt.botId === 'marketing')).toBe(true);

    const prompt = component.visiblePrompts[0];
    component.usePrompt(prompt.prompt);

    expect(component.draft).toBe(prompt.prompt);
  });

  it('does not pretend to send a message when no AI service is configured', () => {
    component.draft = 'Ayúdame a promocionar mi producto';

    component.sendMessage();

    expect(component.statusMessage).toContain('no se envió');
    expect(component.draft).toBe('Ayúdame a promocionar mi producto');
  });
});
