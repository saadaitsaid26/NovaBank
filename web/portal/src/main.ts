import { bootstrapApplication } from '@angular/platform-browser';
import { App } from './app/app';
import { appConfig } from './app/app.config';
import { initAuth } from './app/core/auth';

initAuth().then(() => bootstrapApplication(App, appConfig));
