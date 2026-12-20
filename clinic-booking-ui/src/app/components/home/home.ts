import {Component} from '@angular/core';
import {RouterLink} from '@angular/router';
import {TranslatePipe} from '@ngx-translate/core';
import {HasRolesDirective} from 'keycloak-angular';

@Component({
  standalone: true,
  selector: 'app-home',
  imports: [RouterLink, TranslatePipe, HasRolesDirective],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {}
