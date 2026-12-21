#pragma once

#include <stdbool.h>

typedef void (*AuramoviesAppIconCompletion)(bool);

bool AuramoviesSupportsAlternateAppIcons(void);
bool AuramoviesIsCurrentAlternateAppIcon(const char *name);
void AuramoviesSetAlternateAppIconName(const char *name, AuramoviesAppIconCompletion completion);
