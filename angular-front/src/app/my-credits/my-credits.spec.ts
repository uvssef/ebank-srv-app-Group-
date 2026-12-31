import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../services/auth-service';
import { MyCredits } from './my-credits';

describe('MyCredits', () => {
  it("n'affiche que les demandes du client connecte (donnees fictives)", async () => {
    TestBed.configureTestingModule({
      imports: [MyCredits],
      providers: [provideRouter([]), { provide: AuthService, useValue: { customerId: () => 2 } }],
    });
    const fixture = TestBed.createComponent(MyCredits);
    await fixture.whenStable();
    const text = (fixture.nativeElement as HTMLElement).textContent;
    expect(text).toContain('Travaux maison');
    expect(text).not.toContain('Achat voiture');
  });
});
